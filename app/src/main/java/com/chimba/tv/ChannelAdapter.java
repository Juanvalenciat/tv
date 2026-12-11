package com.chimba.tv;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Responsive, recycled channel cards for one-, two- and three-column catalogues. */
public class ChannelAdapter extends BaseAdapter {
    public interface ChannelClickListener { void onChannelSelected(Channel channel); }
    public interface FavoriteListener { void onFavoriteChanged(Channel channel); }

    private final Context context;
    private final boolean tvMode;
    private final boolean wideLayout;
    private final ChannelClickListener channelClickListener;
    private final FavoriteListener favoriteListener;
    private final List<Channel> items = new ArrayList<>();
    private Set<String> favorites;

    private static class Holder {
        LinearLayout card;
        TextView logo;
        TextView title;
        TextView subtitle;
        TextView favorite;
        TextView play;
        Channel channel;
    }

    public ChannelAdapter(Context context, boolean tvMode, boolean wideLayout, Set<String> favorites,
                          ChannelClickListener channelClickListener, FavoriteListener favoriteListener) {
        this.context = context;
        this.tvMode = tvMode;
        this.wideLayout = wideLayout;
        this.favorites = favorites;
        this.channelClickListener = channelClickListener;
        this.favoriteListener = favoriteListener;
    }

    public void setItems(List<Channel> channels, Set<String> favoriteSet) {
        items.clear();
        items.addAll(channels);
        favorites = favoriteSet;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return items.size(); }
    @Override public Channel getItem(int position) { return items.get(position); }
    @Override public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder holder;
        if (convertView == null) {
            holder = createHolder();
            convertView = holder.card;
            convertView.setTag(holder);
        } else {
            holder = (Holder) convertView.getTag();
        }

        Channel channel = getItem(position);
        holder.channel = channel;
        holder.logo.setText(initials(channel.name));
        holder.logo.setBackground(logoBackground(channel.name));
        holder.title.setText(channel.name);
        holder.subtitle.setText(channel.group + "  ·  " + channel.sourceName);
        boolean isFavorite = favorites != null && favorites.contains(channel.url);
        holder.favorite.setText(isFavorite ? "★" : "☆");
        holder.favorite.setTextColor(isFavorite ? Color.rgb(255, 203, 91) : Color.rgb(122, 140, 165));
        holder.favorite.setContentDescription(isFavorite ? "Quitar de favoritos" : "Agregar a favoritos");
        holder.card.setContentDescription("Reproducir " + channel.name);
        return convertView;
    }

    private Holder createHolder() {
        Holder holder = new Holder();
        int horizontal = dp(tvMode ? 16 : 11);
        int vertical = dp(tvMode ? 11 : 8);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(horizontal, vertical, horizontal, vertical);
        card.setBackgroundResource(R.drawable.row_selector);
        card.setFocusable(true);
        card.setClickable(true);
        card.setMinimumHeight(dp(tvMode ? 76 : (wideLayout ? 68 : 66)));
        card.setOnClickListener(v -> openChannel(holder.channel));
        holder.card = card;

        TextView logo = new TextView(context);
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(tvMode ? 16 : 13);
        logo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(tvMode ? 48 : 40), dp(tvMode ? 48 : 40));
        logoParams.rightMargin = dp(tvMode ? 13 : 10);
        card.addView(logo, logoParams);
        holder.logo = logo;

        LinearLayout textColumn = new LinearLayout(context);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        title.setTextColor(Color.WHITE);
        title.setTextSize(tvMode ? 17 : 13);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        textColumn.addView(title);
        holder.title = title;

        TextView subtitle = new TextView(context);
        subtitle.setTextColor(Color.rgb(145, 162, 186));
        subtitle.setTextSize(tvMode ? 12 : 10);
        subtitle.setMaxLines(1);
        subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subParams.topMargin = dp(3);
        textColumn.addView(subtitle, subParams);
        holder.subtitle = subtitle;
        card.addView(textColumn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView favorite = new TextView(context);
        favorite.setTextSize(tvMode ? 23 : 20);
        favorite.setGravity(Gravity.CENTER);
        favorite.setFocusable(true);
        favorite.setClickable(true);
        favorite.setOnClickListener(v -> {
            if (favoriteListener != null && holder.channel != null) favoriteListener.onFavoriteChanged(holder.channel);
        });
        card.addView(favorite, new LinearLayout.LayoutParams(dp(tvMode ? 38 : 34), dp(42)));
        holder.favorite = favorite;

        TextView play = new TextView(context);
        play.setText("▶");
        play.setTextColor(Color.rgb(41, 217, 194));
        play.setTextSize(tvMode ? 16 : 13);
        play.setGravity(Gravity.CENTER);
        play.setBackgroundResource(R.drawable.play_selector);
        play.setFocusable(true);
        play.setClickable(true);
        play.setOnClickListener(v -> openChannel(holder.channel));
        LinearLayout.LayoutParams playParams = new LinearLayout.LayoutParams(dp(tvMode ? 38 : 34), dp(38));
        playParams.leftMargin = dp(4);
        card.addView(play, playParams);
        holder.play = play;
        return holder;
    }

    private void openChannel(Channel channel) {
        if (channelClickListener != null && channel != null) channelClickListener.onChannelSelected(channel);
    }

    private GradientDrawable logoBackground(String value) {
        int hash = value == null ? 0 : value.hashCode();
        int[][] palette = {
                {24, 111, 125}, {47, 80, 139}, {105, 63, 128}, {143, 79, 54},
                {39, 117, 87}, {111, 94, 45}, {50, 96, 117}, {92, 70, 119}
        };
        int[] c = palette[(hash & 0x7fffffff) % palette.length];
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(c[0] + 20, c[1] + 20, c[2] + 20), Color.rgb(c[0], c[1], c[2])});
        bg.setCornerRadius(dp(11));
        return bg;
    }

    private String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "TV";
        String clean = name.trim();
        String[] parts = clean.split("\\s+");
        if (parts.length > 1) return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
        return clean.substring(0, Math.min(2, clean.length())).toUpperCase();
    }

    private int dp(float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}
