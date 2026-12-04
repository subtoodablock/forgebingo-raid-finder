package com.forgebingo.raidfinder.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.forgebingo.raidfinder.core.Models.ApplicationsReply;
import com.forgebingo.raidfinder.core.Models.ListingsReply;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class BoardApiTest
{
	private MockWebServer server;
	private BoardApi api;

	@Before
	public void setUp() throws Exception
	{
		server = new MockWebServer();
		server.start();
		api = new BoardApi(new OkHttpClient(), new Gson());
		api.configure(server.url("/").toString(), "token-0000000000000000");
	}

	@After
	public void tearDown() throws Exception
	{
		server.shutdown();
	}

	private <T> Object[] run(String action, Class<T> type) throws Exception
	{
		final CountDownLatch done = new CountDownLatch(1);
		final AtomicReference<T> ok = new AtomicReference<>();
		final AtomicReference<String> err = new AtomicReference<>();
		api.call(api.action(action), type, v ->
		{
			ok.set(v);
			done.countDown();
		}, e ->
		{
			err.set(e);
			done.countDown();
		});
		assertTrue(done.await(5, TimeUnit.SECONDS));
		return new Object[]{ok.get(), err.get()};
	}

	@Test
	public void sendsActionAndTokenAndReadsListings() throws Exception
	{
		server.enqueue(new MockResponse().setBody("{\"listings\":[{\"id\":\"a\",\"raid\":\"TOB\",\"mode\":\"Normal\",\"size\":5,"
			+ "\"members\":2,\"world\":416,\"leader\":\"Leader\",\"tags\":[\"scythe\"],\"gear\":{\"worn\":[22325],\"inv\":[]},"
			+ "\"mine\":false,\"myApplication\":null,\"somethingNew\":1}]}"));
		final Object[] r = run("list", ListingsReply.class);
		final ListingsReply reply = (ListingsReply) r[0];
		assertEquals(1, reply.listings.size());
		assertEquals("Leader", reply.listings.get(0).leader);
		assertEquals(22325, reply.listings.get(0).gear.worn[0]);
		assertNull(reply.listings.get(0).myApplication);

		final RecordedRequest sent = server.takeRequest();
		assertEquals("POST", sent.getMethod());
		assertEquals("token-0000000000000000", sent.getHeader("X-Rpf-Token"));
		assertEquals("{\"action\":\"list\"}", sent.getBody().readUtf8());
	}

	@Test
	public void passesOnTheServersOwnErrorMessage() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setBody("{\"error\":\"You have too many open applications.\"}"));
		assertEquals("You have too many open applications.", run("apply", ApplicationsReply.class)[1]);
	}

	@Test
	public void survivesRubbishAndOutages() throws Exception
	{
		server.enqueue(new MockResponse().setBody("<html>not json</html>"));
		assertEquals("The server sent a reply that could not be read.", run("list", ListingsReply.class)[1]);

		server.enqueue(new MockResponse().setResponseCode(502).setBody("Bad gateway"));
		assertEquals("The server refused the request (502).", run("list", ListingsReply.class)[1]);

		server.shutdown();
		assertEquals(BoardApi.UNREACHABLE, run("list", ListingsReply.class)[1]);

		api.configure("", "t");
		assertEquals(BoardApi.NO_SERVER, run("list", ListingsReply.class)[1]);
	}
}
