package com.chimba.tv;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;

import java.util.Locale;
@androidx.media3.common.util.UnstableApi
public class PlayerActivity extends Activity {
    public static final String EXTRA_CHANNEL_NAME = "channel_name";
    public static final String EXTRA_CHANNEL_URL = "channel_url";

    private ExoPlayer player;
    private PlayerView playerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        String channelName = getIntent().getStringExtra(EXTRA_CHANNEL_NAME);
        String channelUrl = getIntent().getStringExtra(EXTRA_CHANNEL_URL);
        if (channelUrl == null || channelUrl.trim().isEmpty()) {
            Toast.makeText(this, "No se recibió el enlace del canal.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(Color.BLACK);
        playerView = new PlayerView(this);
        playerView.setUseController(true);
        playerView.setControllerAutoShow(true);
        playerView.setControllerShowTimeoutMs(5000);
        playerView.setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS);
        playerView.setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT);
        playerView.setContentDescription(channelName == null ? "Reproductor CHIMBA TV" : channelName);
        playerView.setKeepScreenOn(true);
        container.addView(playerView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(container);

        // A few IPTV hosts redirect between HTTP and HTTPS and require a browser-like user agent.
        DefaultHttpDataSource.Factory httpFactory = new DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36 CHIMBA-TV")
                .setConnectTimeoutMs(15000)
                .setReadTimeoutMs(20000)
                .setAllowCrossProtocolRedirects(true);

        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(httpFactory))
                .build();
        playerView.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException error) {
               String reason = error.getMessage();
if (reason == null || reason.trim().isEmpty()) {
    reason = "Error de reproducción";
}
                Toast.makeText(PlayerActivity.this,
                        "No se pudo reproducir " + (channelName == null ? "el canal" : channelName)
                                + ". " + reason,
                        Toast.LENGTH_LONG).show();
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_READY) {
                    // Playback has started; keep the screen awake while the stream is playing.
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            }
        });

        MediaItem.Builder mediaItem = new MediaItem.Builder().setUri(Uri.parse(channelUrl));
        String normalizedUrl = channelUrl.toLowerCase(Locale.ROOT);
        if (normalizedUrl.contains(".m3u8")) {
            mediaItem.setMimeType(MimeTypes.APPLICATION_M3U8);
        } else if (normalizedUrl.contains(".mpd")) {
            mediaItem.setMimeType(MimeTypes.APPLICATION_MPD);
        }

        player.setMediaItem(mediaItem.build());
        player.prepare();
        player.play();
        playerView.requestFocus();
    }

    @Override
    protected void onStop() {
        releasePlayer();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }

    private void releasePlayer() {
        if (player != null) {
            if (playerView != null) playerView.setPlayer(null);
            player.release();
            player = null;
        }
    }
}
