package com.chimba.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.WindowCompat;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CHIMBA TV Premium. Responsive Android interface for phones, Android TV and TV sticks.
 * The two bundled/base playlists are always loaded; users may add more M3U sources.
 @androidx.media3.common.util.UnstableApi
public class MainActivity extends Activity {
public class MainActivity extends Activity {
    private static final String PRIMARY_PLAYLIST_URL = "https://iptv-org.github.io/iptv/index.m3u";
    private static final String SPORTS_ASSET = "canales_deportes.m3u";
    private static final String PREFS_NAME = "chimba_tv_settings";
    private static final String PREF_FAVORITES = "favorite_channel_urls";
    private static final String PREF_CUSTOM_FILES = "custom_playlist_files";
    private static final String PREF_CUSTOM_URLS = "custom_playlist_urls";
    private static final int REQUEST_M3U_FILE = 404;

    private static final String SECTION_HOME = "Inicio";
    private static final String SECTION_LIVE = "TV en vivo";
    private static final String SECTION_SPORTS = "Deportes";
    private static final String SECTION_MOVIES = "Películas";
    private static final String SECTION_SERIES = "Series";
    private static final String SECTION_KIDS = "Infantil";
    private static final String SECTION_FAVORITES = "Favoritos";
    private static final String SECTION_MUSIC = "Música";
    private static final String SECTION_LISTS = "Mis listas";

    private final String[] sections = {
            SECTION_HOME, SECTION_LIVE, SECTION_SPORTS, SECTION_MOVIES,
            SECTION_SERIES, SECTION_KIDS, SECTION_FAVORITES, SECTION_MUSIC, SECTION_LISTS
    };
    private final String[] sectionIcons = {"⌂", "▣", "⚽", "▤", "▥", "✦", "☆", "♫", "☷"};

    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final List<Channel> allChannels = new ArrayList<>();
    private final Set<String> favorites = new HashSet<>();
    private final Map<String, Integer> sourceCounts = new HashMap<>();

    private LinearLayout root;
    private LinearLayout mainContent;
    private LinearLayout navigationContainer;
    private GridView channelGrid;
    private FrameLayout contentFrame;
    private LinearLayout listManager;
    private EditText searchInput;
    private TextView statusText;
    private TextView emptyText;
    private ProgressBar progressBar;
    private ChannelAdapter adapter;

    private boolean tvMode;
    private boolean wideLayout;
    private boolean loading;
    private boolean reloadRequested;
    private String selectedSection = SECTION_HOME;
    private String searchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, true);
        window.setStatusBarColor(Color.rgb(7, 12, 22));
        window.setNavigationBarColor(Color.rgb(5, 8, 15));

        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_TYPE_MASK;
        tvMode = uiMode == Configuration.UI_MODE_TYPE_TELEVISION
                || getResources().getConfiguration().smallestScreenWidthDp >= 600;
        wideLayout = tvMode || getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> savedFavorites = prefs.getStringSet(PREF_FAVORITES, Collections.emptySet());
        favorites.addAll(savedFavorites);

        buildInterface();
        loadPlaylists();
    }

    private void buildInterface() {
        wideLayout = tvMode || getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        root = new LinearLayout(this);
        root.setOrientation(wideLayout ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(7, 12, 22));
        setContentView(root);

        if (wideLayout) buildSidebar();

        mainContent = new LinearLayout(this);
        mainContent.setOrientation(LinearLayout.VERTICAL);
        mainContent.setPadding(dp(wideLayout ? 18 : 16), dp(wideLayout ? 10 : 10),
                dp(wideLayout ? 18 : 16), dp(6));
        LinearLayout.LayoutParams mainParams = wideLayout
                ? new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT);
        root.addView(mainContent, mainParams);

        if (wideLayout) addWideToolbar();
        else addPhoneHeader();

        if (SECTION_HOME.equals(selectedSection)) addHeroBanner();
        addSearchBar();
        if (!wideLayout) addPhoneNavigation();
        addSectionHeading();
        addContentArea();
    }

    private void buildSidebar() {
        int sidebarWidth = tvMode ? 208 : 116;
        ScrollView sideScroll = new ScrollView(this);
        sideScroll.setFillViewport(true);
        sideScroll.setBackgroundColor(Color.rgb(10, 17, 30));
        root.addView(sideScroll, new LinearLayout.LayoutParams(dp(sidebarWidth),
                LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout sidebar = new LinearLayout(this);
        sidebar.setOrientation(LinearLayout.VERTICAL);
        sidebar.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        sidebar.setPadding(dp(8), dp(14), dp(8), dp(12));
        sideScroll.addView(sidebar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        ImageView brand = new ImageView(this);
        brand.setImageResource(R.mipmap.ic_launcher);
        brand.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        brand.setContentDescription("CHIMBA TV");
        sidebar.addView(brand, new LinearLayout.LayoutParams(dp(tvMode ? 76 : 54), dp(tvMode ? 76 : 54)));

        TextView brandName = text("CHIMBA TV", tvMode ? 19 : 13, Color.WHITE, true);
        brandName.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams brandNameParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brandNameParams.topMargin = dp(4);
        sidebar.addView(brandName, brandNameParams);

        TextView premium = text("PREMIUM", 9, Color.rgb(41, 217, 194), true);
        premium.setGravity(Gravity.CENTER);
        sidebar.addView(premium);

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(35, 48, 67));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        dividerParams.topMargin = dp(12);
        dividerParams.bottomMargin = dp(10);
        sidebar.addView(divider, dividerParams);

        for (int i = 0; i < sections.length; i++) {
            final String section = sections[i];
            TextView item = new TextView(this);
            item.setText(sectionIcons[i] + (tvMode ? "   " : "  ") + section);
            item.setTextColor(Color.WHITE);
            item.setTextSize(tvMode ? 15 : 10);
            item.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(tvMode ? 16 : 7), 0, dp(4), 0);
            item.setSingleLine(true);
            item.setFocusable(true);
            item.setClickable(true);
            item.setBackgroundResource(R.drawable.nav_selector);
            item.setSelected(section.equals(selectedSection));
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(tvMode ? 48 : 40));
            itemParams.bottomMargin = dp(5);
            sidebar.addView(item, itemParams);
            item.setOnClickListener(v -> selectSection(section));
        }

        TextView add = text("＋  " + (tvMode ? "Agregar lista" : "Agregar M3U"), tvMode ? 14 : 10,
                Color.rgb(41, 217, 194), true);
        add.setGravity(Gravity.CENTER);
        add.setPadding(dp(4), dp(8), dp(4), dp(8));
        add.setBackgroundResource(R.drawable.chip_selector);
        add.setFocusable(true);
        add.setClickable(true);
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(tvMode ? 48 : 42));
        addParams.topMargin = dp(10);
        sidebar.addView(add, addParams);
        add.setOnClickListener(v -> showAddPlaylistDialog());
    }

    private void addPhoneHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        mainContent.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54)));

        ImageView brand = new ImageView(this);
        brand.setImageResource(R.mipmap.ic_launcher);
        brand.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        header.addView(brand, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.setPadding(dp(9), 0, 0, 0);
        titleColumn.setGravity(Gravity.CENTER_VERTICAL);
        titleColumn.addView(text("CHIMBA TV", 21, Color.WHITE, true));
        titleColumn.addView(text("Tu televisión, en un solo lugar", 10, Color.rgb(143, 160, 185), false));
        header.addView(titleColumn, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        header.addView(actionButton("＋", "Agregar lista M3U", this::showAddPlaylistDialog),
                new LinearLayout.LayoutParams(dp(42), dp(42)));
        header.addView(actionButton("↻", "Actualizar canales", this::loadPlaylists),
                new LinearLayout.LayoutParams(dp(42), dp(42)));
    }

    private void addWideToolbar() {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        mainContent.addView(toolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(tvMode ? 58 : 44)));

        LinearLayout titleColumn = new LinearLayout(this);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.setGravity(Gravity.CENTER_VERTICAL);
        titleColumn.addView(text(SECTION_LISTS.equals(selectedSection) ? "Mis listas" : "Explora CHIMBA TV",
                tvMode ? 23 : 18, Color.WHITE, true));
        titleColumn.addView(text("Entretenimiento para todos", tvMode ? 12 : 10,
                Color.rgb(139, 157, 182), false));
        toolbar.addView(titleColumn, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        toolbar.addView(actionButton("＋ Lista", "Agregar lista M3U", this::showAddPlaylistDialog),
                new LinearLayout.LayoutParams(dp(tvMode ? 112 : 92), dp(tvMode ? 44 : 36)));
        toolbar.addView(actionButton("↻", "Actualizar listas", this::loadPlaylists),
                new LinearLayout.LayoutParams(dp(tvMode ? 54 : 42), dp(tvMode ? 44 : 36)));
    }

    private void addHeroBanner() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(wideLayout ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(6), dp(6), dp(6), dp(6));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(19, 35, 57), Color.rgb(7, 12, 22)});
        background.setCornerRadius(dp(18));
        hero.setBackground(background);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            hero.setClipToOutline(true);
            hero.setElevation(dp(2));
        }

        int heroHeight = tvMode ? 174 : (wideLayout ? 92 : 176);
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(heroHeight));
        heroParams.topMargin = dp(8);
        heroParams.bottomMargin = dp(8);
        mainContent.addView(hero, heroParams);

        ImageView artwork = new ImageView(this);
        artwork.setImageResource(R.drawable.chimba_hero);
        artwork.setScaleType(ImageView.ScaleType.FIT_CENTER);
        artwork.setBackgroundColor(Color.rgb(5, 9, 17));
        artwork.setContentDescription("Imagen original de CHIMBA TV");
        if (wideLayout) {
            hero.addView(artwork, new LinearLayout.LayoutParams(dp(heroHeight * 16f / 9f),
                    LinearLayout.LayoutParams.MATCH_PARENT));
            LinearLayout copy = new LinearLayout(this);
            copy.setOrientation(LinearLayout.VERTICAL);
            copy.setGravity(Gravity.CENTER_VERTICAL);
            copy.setPadding(dp(tvMode ? 24 : 14), dp(8), dp(12), dp(8));
            copy.addView(text("TU ENTRETENIMIENTO", tvMode ? 12 : 9,
                    Color.rgb(41, 217, 194), true));
            TextView headline = text("Todo en un solo lugar", tvMode ? 25 : 17, Color.WHITE, true);
            headline.setMaxLines(2);
            LinearLayout.LayoutParams headParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            headParams.topMargin = dp(6);
            copy.addView(headline, headParams);
            TextView detail = text("TV en vivo  •  Deportes  •  Películas  •  Series",
                    tvMode ? 14 : 10, Color.rgb(169, 186, 208), false);
            detail.setMaxLines(2);
            LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            detailParams.topMargin = dp(7);
            copy.addView(detail, detailParams);
            hero.addView(copy, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 0.95f));
        } else {
            hero.addView(artwork, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        }
    }

    private void addSearchBar() {
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setPadding(dp(13), 0, dp(13), 0);
        searchRow.setBackgroundResource(R.drawable.bg_search);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(tvMode ? 54 : 46));
        params.topMargin = dp(3);
        params.bottomMargin = dp(6);
        mainContent.addView(searchRow, params);

        TextView icon = text("⌕", tvMode ? 26 : 23, Color.rgb(41, 217, 194), true);
        searchRow.addView(icon);
        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setHintTextColor(Color.rgb(126, 143, 168));
        searchInput.setHint("Buscar canal, equipo o categoría...");
        searchInput.setTextSize(tvMode ? 17 : 14);
        searchInput.setPadding(dp(9), 0, dp(4), 0);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
        searchInput.setText(searchQuery);
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                filterChannels();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void addPhoneNavigation() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFillViewport(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(43));
        params.bottomMargin = dp(5);
        mainContent.addView(scroll, params);
        navigationContainer = new LinearLayout(this);
        navigationContainer.setOrientation(LinearLayout.HORIZONTAL);
        navigationContainer.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(navigationContainer, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT, HorizontalScrollView.LayoutParams.MATCH_PARENT));
        for (int i = 0; i < sections.length; i++) {
            final String section = sections[i];
            TextView chip = new TextView(this);
            chip.setText(sectionIcons[i] + "  " + section);
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(11);
            chip.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(13), 0, dp(13), 0);
            chip.setSingleLine(true);
            chip.setBackgroundResource(R.drawable.chip_selector);
            chip.setSelected(section.equals(selectedSection));
            chip.setFocusable(true);
            chip.setClickable(true);
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(34));
            chipParams.rightMargin = dp(7);
            navigationContainer.addView(chip, chipParams);
            chip.setOnClickListener(v -> selectSection(section));
        }
    }

    private void addSectionHeading() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(tvMode ? 42 : 34));
        rowParams.topMargin = dp(1);
        mainContent.addView(row, rowParams);

        String heading = SECTION_HOME.equals(selectedSection) ? "Para descubrir" : selectedSection;
        row.addView(text(heading, tvMode ? 20 : 15, Color.WHITE, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        statusText = text(loading ? "Cargando listas..." : formatCount(allChannels.size()),
                tvMode ? 13 : 11, Color.rgb(145, 162, 186), false);
        statusText.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        row.addView(statusText);
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        progressBar.setIndeterminate(true);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(dp(18), dp(18));
        progressParams.leftMargin = dp(7);
        row.addView(progressBar, progressParams);
    }

    private void addContentArea() {
        contentFrame = new FrameLayout(this);
        mainContent.addView(contentFrame, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        channelGrid = new GridView(this);
        channelGrid.setSelector(android.R.color.transparent);
        channelGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        channelGrid.setHorizontalSpacing(dp(9));
        channelGrid.setVerticalSpacing(dp(8));
        channelGrid.setPadding(0, dp(3), 0, dp(6));
        channelGrid.setClipToPadding(false);
        int widthDp = (int) (getResources().getDisplayMetrics().widthPixels /
                getResources().getDisplayMetrics().density);
        int columns = tvMode ? 3 : (wideLayout && widthDp >= 620 ? 2 : 1);
        channelGrid.setNumColumns(columns);
        adapter = new ChannelAdapter(this, tvMode, wideLayout, favorites,
                this::playChannel, this::toggleFavorite);
        channelGrid.setAdapter(adapter);
        contentFrame.addView(channelGrid, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        emptyText = text("Estamos preparando tus canales...", tvMode ? 18 : 14,
                Color.rgb(145, 162, 186), false);
        emptyText.setGravity(Gravity.CENTER);
        contentFrame.addView(emptyText, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        channelGrid.setEmptyView(emptyText);

        if (SECTION_LISTS.equals(selectedSection)) {
            channelGrid.setVisibility(View.GONE);
            emptyText.setVisibility(View.GONE);
            buildListManager();
        } else {
            filterChannels();
        }
    }

    private void buildListManager() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contentFrame.addView(scroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        listManager = new LinearLayout(this);
        listManager.setOrientation(LinearLayout.VERTICAL);
        listManager.setPadding(0, dp(6), 0, dp(18));
        scroll.addView(listManager);

        TextView intro = text("Tus listas base siempre estarán aquí. Puedes añadir más archivos o enlaces M3U cuando quieras.",
                tvMode ? 14 : 12, Color.rgb(154, 171, 194), false);
        intro.setPadding(dp(3), dp(3), dp(3), dp(12));
        listManager.addView(intro);

        addPlaylistCard("Lista principal", "Catálogo internacional IPTV-org", true,
                sourceCounts.get("IPTV-org"), null, null);
        addPlaylistCard("Deportes y canales adicionales", "Lista M3U integrada en CHIMBA TV · 584 entradas originales",
                true, sourceCounts.get("Deportes base"), null, null);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> files = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_FILES, Collections.emptySet()));
        Set<String> urls = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_URLS, Collections.emptySet()));
        int customPlaylistCount = files.size() + urls.size();

        TextView customHeading = text("LISTAS AGREGADAS (" + customPlaylistCount + ")",
                tvMode ? 13 : 11, Color.rgb(41, 217, 194), true);
        customHeading.setPadding(dp(3), dp(12), dp(3), dp(7));
        listManager.addView(customHeading);

        if (customPlaylistCount == 0) {
            TextView noCustomLists = text(
                    "No hay listas M3U importadas guardadas. Cuando agregues un archivo o enlace, aparecerá aquí con su opción para eliminar.",
                    tvMode ? 13 : 11, Color.rgb(145, 162, 186), false);
            noCustomLists.setPadding(dp(3), dp(2), dp(3), dp(10));
            listManager.addView(noCustomLists);
        }

        for (String uriText : files) {
            Uri uri = Uri.parse(uriText);
            String name = displayName(uri);
            addPlaylistCard(name, "Archivo importado desde este dispositivo", false,
                    sourceCounts.get(name), uriText, null);
        }
        for (String url : urls) {
            String name = playlistNameFromUrl(url);
            addPlaylistCard(name, url, false, sourceCounts.get(name), null, url);
        }

        // Keep a clearly visible delete/management action even when no custom row is present.
        TextView removeButton = text("▣  ADMINISTRAR / ELIMINAR LISTAS M3U", tvMode ? 14 : 11,
                Color.rgb(255, 139, 139), true);
        removeButton.setGravity(Gravity.CENTER);
        removeButton.setPadding(dp(10), dp(12), dp(10), dp(12));
        GradientDrawable removeBg = new GradientDrawable();
        removeBg.setColor(Color.rgb(43, 25, 35));
        removeBg.setCornerRadius(dp(13));
        removeBg.setStroke(dp(1), Color.rgb(112, 58, 72));
        removeButton.setBackground(removeBg);
        removeButton.setFocusable(true);
        removeButton.setClickable(true);
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        removeParams.topMargin = dp(8);
        listManager.addView(removeButton, removeParams);
        removeButton.setOnClickListener(v -> showRemovePlaylistDialog());

        TextView addButton = text("＋  AGREGAR OTRA LISTA M3U", tvMode ? 16 : 13,
                Color.rgb(7, 18, 29), true);
        addButton.setGravity(Gravity.CENTER);
        addButton.setPadding(dp(12), dp(13), dp(12), dp(13));
        GradientDrawable addBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(41, 217, 194), Color.rgb(31, 157, 173)});
        addBg.setCornerRadius(dp(14));
        addButton.setBackground(addBg);
        addButton.setFocusable(true);
        addButton.setClickable(true);
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        addParams.topMargin = dp(10);
        listManager.addView(addButton, addParams);
        addButton.setOnClickListener(v -> showAddPlaylistDialog());
    }

    private void addPlaylistCard(String name, String description, boolean builtIn, Integer count,
                                 String uriToRemove, String urlToRemove) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(12), dp(12));
        card.setBackgroundResource(R.drawable.row_selector);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(8);
        listManager.addView(card, cardParams);

        TextView icon = text("☷", tvMode ? 25 : 22, Color.rgb(41, 217, 194), true);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setColor(Color.rgb(21, 49, 61));
        iconBg.setCornerRadius(dp(12));
        icon.setBackground(iconBg);
        card.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(12), 0, dp(8), 0);
        details.addView(text(name, tvMode ? 16 : 13, Color.WHITE, true));
        TextView desc = text(description, tvMode ? 12 : 10, Color.rgb(145, 162, 186), false);
        desc.setMaxLines(2);
        details.addView(desc);
        String countLabel = count == null ? (builtIn ? "Incluida" : "Lista agregada")
                : String.format(Locale.getDefault(), "%s · %,d canales", builtIn ? "Incluida" : "Agregada", count);
        details.addView(text(countLabel, 9, Color.rgb(41, 217, 194), true));
        card.addView(details, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (builtIn) {
            TextView lock = text("✓", 20, Color.rgb(41, 217, 194), true);
            lock.setGravity(Gravity.CENTER);
            card.addView(lock, new LinearLayout.LayoutParams(dp(30), dp(36)));
        } else {
            TextView remove = text("ELIMINAR", tvMode ? 11 : 9, Color.rgb(255, 139, 139), true);
            remove.setGravity(Gravity.CENTER);
            remove.setPadding(dp(7), dp(5), dp(7), dp(5));
            remove.setBackgroundResource(R.drawable.chip_selector);
            remove.setContentDescription("Eliminar lista " + name);
            remove.setFocusable(true);
            remove.setClickable(true);
            card.addView(remove, new LinearLayout.LayoutParams(dp(tvMode ? 82 : 68), dp(38)));
            remove.setOnClickListener(v -> confirmRemovePlaylist(name, uriToRemove, urlToRemove));
        }
    }

    private void showRemovePlaylistDialog() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> files = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_FILES, Collections.emptySet()));
        Set<String> urls = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_URLS, Collections.emptySet()));

        List<String> labels = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<String> uriValues = new ArrayList<>();
        List<String> urlValues = new ArrayList<>();

        for (String uriText : files) {
            String name = displayName(Uri.parse(uriText));
            labels.add("Archivo · " + name);
            names.add(name);
            uriValues.add(uriText);
            urlValues.add(null);
        }
        for (String url : urls) {
            String name = playlistNameFromUrl(url);
            labels.add("Enlace · " + name);
            names.add(name);
            uriValues.add(null);
            urlValues.add(url);
        }

        if (labels.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("No hay listas para eliminar")
                    .setMessage("CHIMBA TV no encuentra archivos ni enlaces M3U personalizados guardados. Las dos listas base están protegidas y no se pueden eliminar desde aquí.")
                    .setPositiveButton("Entendido", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Selecciona la lista que quieres eliminar")
                .setItems(labels.toArray(new String[0]), (dialog, which) ->
                        confirmRemovePlaylist(names.get(which), uriValues.get(which), urlValues.get(which)))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void selectSection(String section) {
        if (section == null || section.equals(selectedSection)) return;
        selectedSection = section;
        buildInterface();
        if (!SECTION_LISTS.equals(section)) filterChannels();
    }

    private void filterChannels() {
        if (adapter == null || SECTION_LISTS.equals(selectedSection)) return;
        String query = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        List<Channel> filtered = new ArrayList<>();
        for (Channel channel : allChannels) {
            String group = channel.group.toLowerCase(Locale.ROOT);
            String name = channel.name.toLowerCase(Locale.ROOT);
            if (SECTION_FAVORITES.equals(selectedSection) && !favorites.contains(channel.url)) continue;
            if (SECTION_SPORTS.equals(selectedSection)
                    && !(group.contains("deporte") || group.contains("sport") || group.contains("espn")
                    || name.contains("espn") || name.contains("sport") || name.contains("futbol")
                    || name.contains("fútbol"))) continue;
            if (SECTION_MOVIES.equals(selectedSection)
                    && !(group.contains("película") || group.contains("pelicula") || group.contains("movie")
                    || group.contains("cine") || name.contains("película") || name.contains("movie"))) continue;
            if (SECTION_SERIES.equals(selectedSection)
                    && !(group.contains("serie") || group.contains("series") || name.contains("series"))) continue;
            if (SECTION_KIDS.equals(selectedSection)
                    && !(group.contains("infantil") || group.contains("kids") || group.contains("cartoon")
                    || name.contains("kids") || name.contains("cartoon"))) continue;
            if (SECTION_MUSIC.equals(selectedSection)
                    && !(group.contains("música") || group.contains("musica") || group.contains("music"))) continue;
            if (SECTION_LIVE.equals(selectedSection)
                    && (group.contains("película") || group.contains("pelicula") || group.contains("movie")
                    || group.contains("serie") || group.contains("infantil") || group.contains("kids"))) continue;
            if (!query.isEmpty() && !name.contains(query) && !group.contains(query)
                    && !channel.sourceName.toLowerCase(Locale.ROOT).contains(query)) continue;
            filtered.add(channel);
        }
        adapter.setItems(filtered, favorites);
        if (emptyText != null) {
            if (allChannels.isEmpty()) emptyText.setText("Cargando canales de tus listas...");
            else if (filtered.isEmpty()) emptyText.setText("No encontramos canales con esos filtros.");
        }
    }

    private void loadPlaylists() {
        if (loading) {
            reloadRequested = true;
            return;
        }
        loading = true;
        updateLoadingState();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> customFiles = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_FILES, Collections.emptySet()));
        Set<String> customUrls = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_URLS, Collections.emptySet()));

        executor.execute(() -> {
            LinkedHashMap<String, Channel> unique = new LinkedHashMap<>();
            Map<String, Integer> counts = new HashMap<>();
            List<String> errors = new ArrayList<>();

            // Load the bundled sports list first so channels are available immediately,
            // even while the larger online catalogue is still downloading.
            try (InputStream input = getAssets().open(SPORTS_ASSET)) {
                List<Channel> sports = M3uParser.parse(input, "Deportes base");
                mergeChannels(unique, counts, "Deportes base", sports);
            } catch (Exception e) {
                errors.add("Lista deportiva: " + safeMessage(e));
            }

            // User-imported files are local and can also be loaded before network sources.
            for (String uriText : customFiles) {
                Uri uri = Uri.parse(uriText);
                String name = displayName(uri);
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new IllegalStateException("No se pudo abrir el archivo");
                    mergeChannels(unique, counts, name, M3uParser.parse(input, name));
                } catch (Exception e) {
                    errors.add(name + ": " + safeMessage(e));
                }
            }

            publishPlaylistSnapshot(unique, counts, errors, false);

            // Base playlist 1: the original online catalog used by the first working build.
            try {
                List<Channel> primary = downloadPlaylist(PRIMARY_PLAYLIST_URL, "IPTV-org");
                mergeChannels(unique, counts, "IPTV-org", primary);
            } catch (Exception e) {
                errors.add("Lista principal: " + safeMessage(e));
            }

            for (String url : customUrls) {
                String name = playlistNameFromUrl(url);
                try {
                    mergeChannels(unique, counts, name, downloadPlaylist(url, name));
                } catch (Exception e) {
                    errors.add(name + ": " + safeMessage(e));
                }
            }

            publishPlaylistSnapshot(unique, counts, errors, true);
        });
    }

    private void publishPlaylistSnapshot(Map<String, Channel> unique, Map<String, Integer> counts,
                                         List<String> errors, boolean finished) {
        List<Channel> result = new ArrayList<>(unique.values());
        Map<String, Integer> countSnapshot = new HashMap<>(counts);
        List<String> errorSnapshot = new ArrayList<>(errors);
        runOnUiThread(() -> {
            allChannels.clear();
            allChannels.addAll(result);
            sourceCounts.clear();
            sourceCounts.putAll(countSnapshot);
            loading = !finished;
            updateLoadingState();
            if (SECTION_LISTS.equals(selectedSection)) buildInterface();
            else filterChannels();

            String status = formatCount(allChannels.size());
            if (!finished) status += " · cargando catálogo principal...";
            if (!errorSnapshot.isEmpty()) status += " · algunas fuentes no respondieron";
            if (statusText != null) statusText.setText(status);
            if (finished && !errorSnapshot.isEmpty() && allChannels.isEmpty()) {
                Toast.makeText(MainActivity.this, "No se pudieron cargar las listas. Revisa tu conexión.",
                        Toast.LENGTH_LONG).show();
            } else if (finished && !errorSnapshot.isEmpty()) {
                Toast.makeText(MainActivity.this, "Se cargaron las listas disponibles; una o más fuentes fallaron.",
                        Toast.LENGTH_LONG).show();
            }
            if (finished && reloadRequested) {
                reloadRequested = false;
                loadPlaylists();
            }
        });
    }

    private List<Channel> downloadPlaylist(String urlText, String sourceName) throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlText);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(60000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) CHIMBA-TV/2.0");
            connection.setRequestProperty("Accept", "application/x-mpegURL, audio/x-mpegurl, */*");
            connection.connect();
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) throw new IllegalStateException("Respuesta HTTP " + code);
            try (InputStream input = connection.getInputStream()) {
                return M3uParser.parse(input, sourceName);
            }
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void mergeChannels(Map<String, Channel> unique, Map<String, Integer> counts,
                               String sourceName, List<Channel> channels) {
        counts.put(sourceName, channels.size());
        for (Channel channel : channels) {
            if (channel.url == null || channel.url.trim().isEmpty()) continue;
            String localizedGroup = localizeGroup(channel.group);
            Channel normalized = new Channel(channel.name, channel.url, localizedGroup,
                    channel.logo, sourceName);
           if (unique.get(normalized.url) == null) {
    unique.put(normalized.url, normalized);
}
        }
    }

    private String localizeGroup(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "Otros";
        String group = raw.replace("EspaÃ±a", "España").replace("Espa\u00c3\u00b1a", "España").trim();
        String lower = group.toLowerCase(Locale.ROOT);
        if (lower.contains("sport") || lower.contains("deporte") || lower.contains("espn")) return "Deportes";
        if (lower.contains("pelicul") || lower.contains("movie") || lower.contains("film") || lower.contains("cine")) return "Películas";
        if (lower.contains("serie")) return "Series";
        if (lower.contains("infantil") || lower.contains("kids") || lower.contains("cartoon")) return "Infantil";
        if (lower.contains("music") || lower.contains("música") || lower.contains("musica")) return "Música";
        if (lower.contains("news") || lower.contains("noticia")) return "Noticias";
        if (lower.contains("document")) return "Documentales";
        if (lower.contains("entertainment")) return "Entretenimiento";
        if (lower.contains("religion")) return "Religión";
        if (lower.contains("latinamerica") || lower.contains("latinoamerica") || lower.contains("latin america")) return "Latinoamérica";
        if (lower.equals("latin")) return "Latino";
        if (lower.contains("europe")) return "Europa";
        if (lower.contains("spain")) return "España";
        if (lower.contains("online")) return "Fuentes en línea";
        if (group.equals("-") || lower.equals("otros")) return "Otros";
        if (lower.equals("general") || lower.equals("live") || lower.equals("tv")) return "TV en vivo";
        return group;
    }

    private void updateLoadingState() {
        if (statusText != null) statusText.setText(loading ? "Cargando tus listas..." : formatCount(allChannels.size()));
        if (progressBar != null) progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (emptyText != null && loading && allChannels.isEmpty()) emptyText.setText("Cargando canales de tus listas...");
    }

    private String formatCount(int count) {
        return String.format(Locale.getDefault(), "%,d canales disponibles", count);
    }

    private void showAddPlaylistDialog() {
        String[] options = {"Importar archivo M3U del dispositivo", "Agregar enlace de una lista M3U"};
        new AlertDialog.Builder(this)
                .setTitle("Agregar lista de reproducción")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) openM3uPicker();
                    else showUrlDialog();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void openM3uPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/x-mpegurl", "application/x-mpegURL", "application/vnd.apple.mpegurl", "text/plain", "application/octet-stream"});
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_M3U_FILE);
        } catch (Exception e) {
            Toast.makeText(this, "No fue posible abrir el selector de archivos.", Toast.LENGTH_LONG).show();
        }
    }

    private void showUrlDialog() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setHint("https://servidor.com/lista.m3u");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        int pad = dp(12);
        input.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(this)
                .setTitle("Enlace de lista M3U")
                .setMessage("Pega la dirección web de tu lista. Las dos listas base no se modificarán.")
                .setView(input)
                .setPositiveButton("Agregar", (dialog, which) -> {
                    String url = input.getText().toString().trim();
                    if (!(url.startsWith("https://") || url.startsWith("http://"))) {
                        Toast.makeText(this, "Ingresa un enlace que comience por http:// o https://", Toast.LENGTH_LONG).show();
                        return;
                    }
                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    Set<String> urls = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_URLS, Collections.emptySet()));
                    urls.add(url);
                    prefs.edit().putStringSet(PREF_CUSTOM_URLS, urls).apply();
                    selectedSection = SECTION_LISTS;
                    buildInterface();
                    loadPlaylists();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
@android.annotation.SuppressLint("WrongConstant")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_M3U_FILE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            final int takeFlags = data.getFlags()
        & (Intent.FLAG_GRANT_READ_URI_PERMISSION
        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

if (takeFlags != 0) {
    getContentResolver().takePersistableUriPermission(uri, takeFlags);
}
        } catch (Exception ignored) {
            // Some document providers do not offer persistable grants; the current session can still read it.
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> files = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_FILES, Collections.emptySet()));
        files.add(uri.toString());
        prefs.edit().putStringSet(PREF_CUSTOM_FILES, files).apply();
        selectedSection = SECTION_LISTS;
        buildInterface();
        loadPlaylists();
    }

    private void confirmRemovePlaylist(String name, String uriText, String url) {
        new AlertDialog.Builder(this)
                .setTitle("Quitar lista")
                .setMessage("¿Quieres quitar «" + name + "» de CHIMBA TV? Las dos listas base permanecerán intactas.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Quitar", (dialog, which) -> {
                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    if (uriText != null) {
                        Set<String> files = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_FILES, Collections.emptySet()));
                        files.remove(uriText);
                        prefs.edit().putStringSet(PREF_CUSTOM_FILES, files).apply();
                        try { getContentResolver().releasePersistableUriPermission(Uri.parse(uriText), Intent.FLAG_GRANT_READ_URI_PERMISSION); }
                        catch (Exception ignored) { }
                    }
                    if (url != null) {
                        Set<String> urls = new LinkedHashSet<>(prefs.getStringSet(PREF_CUSTOM_URLS, Collections.emptySet()));
                        urls.remove(url);
                        prefs.edit().putStringSet(PREF_CUSTOM_URLS, urls).apply();
                    }
                    loadPlaylists();
                })
                .show();
    }

    private String displayName(Uri uri) {
        String name = null;
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) name = cursor.getString(index);
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        if (name == null || name.trim().isEmpty()) name = uri.getLastPathSegment();
        if (name == null || name.trim().isEmpty()) name = "Lista importada";
        return name;
    }

    private String playlistNameFromUrl(String url) {
        try {
            String host = new URL(url).getHost();
            return host == null || host.trim().isEmpty() ? "Lista web" : host;
        } catch (Exception e) {
            return "Lista web";
        }
    }
@androidx.media3.common.util.UnstableApi
    private void playChannel(Channel channel) {
        if (channel == null || channel.url == null || channel.url.trim().isEmpty()) {
            Toast.makeText(this, "Este canal no tiene un enlace válido.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(MainActivity.this, PlayerActivity.class);
        intent.putExtra(PlayerActivity.EXTRA_CHANNEL_NAME, channel.name);
        intent.putExtra(PlayerActivity.EXTRA_CHANNEL_URL, channel.url);
        try {
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, "No se pudo abrir el reproductor: " + safeMessage(error), Toast.LENGTH_LONG).show();
        }
    }

    private void toggleFavorite(Channel channel) {
        if (favorites.contains(channel.url)) favorites.remove(channel.url);
        else favorites.add(channel.url);
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit()
                .putStringSet(PREF_FAVORITES, new HashSet<>(favorites)).apply();
        filterChannels();
    }

    private TextView actionButton(String label, String description, Runnable action) {
        TextView button = text(label, tvMode ? 17 : 16, Color.rgb(41, 217, 194), true);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundResource(R.drawable.chip_selector);
        button.setFocusable(true);
        button.setClickable(true);
        button.setContentDescription(description);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return view;
    }

    private String safeMessage(Exception e) {
        String message = e == null ? null : e.getMessage();
        return message == null || message.trim().isEmpty() ? "Error de conexión" : message;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        wideLayout = tvMode || newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE;
        buildInterface();
        if (!SECTION_LISTS.equals(selectedSection)) filterChannels();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
