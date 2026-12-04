package com.forgebingo.raidfinder.core;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.util.function.Consumer;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Talks to the board server. Every call is one POST with {"action": ...}.
 * Callbacks run on OkHttp's thread; callers move to their own thread.
 */
public class BoardApi
{
	private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
	public static final String NO_SERVER = "No server address set.";
	public static final String UNREACHABLE = "Could not reach the server.";

	private final OkHttpClient http;
	private final Gson gson;
	private volatile String baseUrl = "";
	private volatile String token = "";

	public BoardApi(OkHttpClient http, Gson gson)
	{
		this.http = http;
		this.gson = gson;
	}

	public void configure(String baseUrl, String token)
	{
		this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
		this.token = token == null ? "" : token;
	}

	/** Starts a request body for an action; add fields then pass it to {@link #call}. */
	public JsonObject action(String name)
	{
		final JsonObject o = new JsonObject();
		o.addProperty("action", name);
		return o;
	}

	public Gson gson()
	{
		return gson;
	}

	public <T> void call(JsonObject body, Class<T> type, Consumer<T> onOk, Consumer<String> onError)
	{
		final HttpUrl url = HttpUrl.parse(baseUrl);
		if (url == null)
		{
			onError.accept(NO_SERVER);
			return;
		}
		final Request request = new Request.Builder()
			.url(url)
			.header("X-Rpf-Token", token)
			.post(RequestBody.create(JSON, gson.toJson(body)))
			.build();
		http.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				onError.accept(UNREACHABLE);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (Response r = response)
				{
					final ResponseBody rb = r.body();
					final String text = rb == null ? "" : rb.string();
					if (!r.isSuccessful())
					{
						onError.accept(errorText(text, r.code()));
						return;
					}
					final T parsed = gson.fromJson(text, type);
					if (parsed == null)
					{
						onError.accept("The server sent an empty reply.");
						return;
					}
					onOk.accept(parsed);
				}
				catch (IOException | JsonSyntaxException e)
				{
					onError.accept("The server sent a reply that could not be read.");
				}
			}
		});
	}

	private String errorText(String text, int code)
	{
		try
		{
			final Models.ErrorReply e = gson.fromJson(text, Models.ErrorReply.class);
			if (e != null && e.error != null && !e.error.isEmpty())
			{
				return e.error;
			}
		}
		catch (JsonSyntaxException ignored)
		{
			// fall through to the generic message
		}
		return "The server refused the request (" + code + ").";
	}
}
