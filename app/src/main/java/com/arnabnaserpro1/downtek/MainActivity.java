package com.arnabnaserpro1.downtek;

import android.Manifest;
import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
import com.yausername.youtubedl_android.mapper.VideoInfo;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public class MainActivity extends Activity implements DlService.Listener {

    private static final int BG = 0xFF131A17;
    private static final int CARD = 0xFF1C2622;
    private static final int CARD2 = 0xFF232F2A;
    private static final int INK = 0xFFEFE7D9;
    private static final int INK2 = 0xFFC4BBAB;
    private static final int INK3 = 0xFFA29A8C;
    private static final int ACCENT = 0xFF86BBA5;
    private static final int ONACCENT = 0xFF0F1714;

    private EditText urlBox;
    private TextView status;
    private TextView engineLine;
    private TextView infoTitle;
    private TextView infoSub;
    private ImageView thumb;
    private LinearLayout infoCard;
    private ProgressBar progress;
    private Button downloadBtn;
    private Button fetchBtn;
    private RadioGroup qualities;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean busy = false;

    private static final String[] VIDEO_LABELS = {"أعلى جودة متاحة", "١٠٨٠", "٧٢٠", "٤٨٠", "٣٦٠"};
    private static final String[] VIDEO_FORMATS = {
            "bv*+ba/b",
            "bv*[height<=1080]+ba/b[height<=1080]",
            "bv*[height<=720]+ba/b[height<=720]",
            "bv*[height<=480]+ba/b[height<=480]",
            "bv*[height<=360]+ba/b[height<=360]"
    };
    private static final String[] AUDIO_LABELS = {"صوت بس · أحسن جودة", "صوت بس · ١٢٨", "صوت بس · ٩٦"};
    private static final String[] AUDIO_QUALITY = {"0", "128K", "96K"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        buildUi();
        requestNeededPermissions();
        startEngine();
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        DlService.listener = this;
    }

    @Override
    protected void onDestroy() {
        if (DlService.listener == this) DlService.listener = null;
        super.onDestroy();
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private TextView label(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), 0x22EFE7D9);
        box.setBackground(bg);
        int p = dp(14);
        box.setPadding(p, p, p, p);
        return box;
    }

    private Button button(String text, boolean primary) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(primary ? ACCENT : CARD2);
        b.setBackground(bg);
        b.setTextColor(primary ? ONACCENT : INK);
        b.setPadding(dp(14), dp(12), dp(14), dp(12));
        return b;
    }

    private void buildUi() {
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = dp(18);
        root.setPadding(pad, dp(28), pad, dp(28));
        scroll.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = label("داون تك", 30, INK, true);
        root.addView(title);
        TextView sub = label("نزّل فيديو أو صورة على موبايلك", 13, INK3, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        root.addView(sub, subLp);

        LinearLayout urlCard = card();
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(18);
        root.addView(urlCard, cardLp);

        urlBox = new EditText(this);
        urlBox.setHint("الزق لينك الفيديو هنا");
        urlBox.setHintTextColor(INK3);
        urlBox.setTextColor(INK);
        urlBox.setTextSize(14);
        urlBox.setSingleLine(false);
        urlBox.setMaxLines(3);
        urlBox.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlBox.setBackgroundColor(Color.TRANSPARENT);
        urlBox.setPadding(0, dp(4), 0, dp(10));
        urlCard.addView(urlBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout urlRow = new LinearLayout(this);
        urlRow.setOrientation(LinearLayout.HORIZONTAL);
        urlRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button paste = button("لزق", false);
        fetchBtn = button("هات البيانات", true);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.setMarginEnd(dp(8));
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f);
        urlRow.addView(paste, half);
        urlRow.addView(fetchBtn, half2);
        urlCard.addView(urlRow);

        paste.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (t != null) urlBox.setText(t.toString().trim());
            }
        });
        fetchBtn.setOnClickListener(v -> fetchInfo());

        infoCard = card();
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        infoLp.topMargin = dp(12);
        root.addView(infoCard, infoLp);
        infoCard.setVisibility(View.GONE);

        LinearLayout infoRow = new LinearLayout(this);
        infoRow.setOrientation(LinearLayout.HORIZONTAL);
        infoRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        thumb = new ImageView(this);
        LinearLayout.LayoutParams thumbLp = new LinearLayout.LayoutParams(dp(88), dp(64));
        thumbLp.setMarginEnd(dp(12));
        thumb.setLayoutParams(thumbLp);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable tb = new GradientDrawable();
        tb.setColor(CARD2);
        tb.setCornerRadius(dp(12));
        thumb.setBackground(tb);
        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        infoTitle = label("", 14, INK, true);
        infoTitle.setMaxLines(3);
        infoSub = label("", 12, INK3, false);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(4);
        textCol.addView(infoTitle);
        textCol.addView(infoSub, sLp);
        infoRow.addView(thumb);
        infoRow.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        infoCard.addView(infoRow);

        LinearLayout qCard = card();
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp.topMargin = dp(12);
        root.addView(qCard, qLp);
        qCard.addView(label("الجودة", 13, INK2, true));

        qualities = new RadioGroup(this);
        qualities.setOrientation(RadioGroup.VERTICAL);
        qualities.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (int i = 0; i < VIDEO_LABELS.length; i++) {
            qualities.addView(radio(VIDEO_LABELS[i], i));
        }
        for (int i = 0; i < AUDIO_LABELS.length; i++) {
            qualities.addView(radio(AUDIO_LABELS[i], VIDEO_LABELS.length + i));
        }
        ((RadioButton) qualities.getChildAt(0)).setChecked(true);
        qCard.addView(qualities);

        downloadBtn = button("نزّل", true);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = dp(16);
        root.addView(downloadBtn, dLp);
        downloadBtn.setOnClickListener(v -> startDownload());

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        pLp.topMargin = dp(12);
        progress.setVisibility(View.GONE);
        root.addView(progress, pLp);

        status = label("", 13, INK2, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(8);
        root.addView(status, stLp);

        engineLine = label("", 11, INK3, false);
        engineLine.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eLp.topMargin = dp(22);
        root.addView(engineLine, eLp);

        Button update = button("حدّث المحرك", false);
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        uLp.topMargin = dp(8);
        uLp.gravity = Gravity.CENTER;
        root.addView(update, uLp);
        update.setOnClickListener(v -> updateEngine());

        TextView note = label("الملفات بتنزل في مجلد Download/DownTek وبتظهر في المعرض. الملف بينزل زي ما هو من الموقع.", 11, INK3, false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nLp.topMargin = dp(18);
        root.addView(note, nLp);

        setContentView(scroll);
    }

    private RadioButton radio(String text, int index) {
        RadioButton r = new RadioButton(this);
        r.setText(text);
        r.setTextSize(14);
        r.setTextColor(INK2);
        r.setId(1000 + index);
        r.setPadding(0, dp(6), 0, dp(6));
        return r;
    }

    private void requestNeededPermissions() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        } else if (Build.VERSION.SDK_INT <= 28) {
            if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 2);
            }
        }
    }

    private void startEngine() {
        engineLine.setText("بنجهّز المحرك… أول مرة بياخد شوية وقت.");
        new Thread(() -> {
            Engine.init(MainActivity.this);
            ui.post(() -> {
                if (Engine.ready) {
                    engineLine.setText("المحرك جاهز" + (Engine.version.isEmpty() ? "" : " · yt-dlp " + Engine.version));
                } else {
                    engineLine.setText("المحرك مشتغلش: " + Engine.error);
                }
            });
        }).start();
    }

    private void updateEngine() {
        engineLine.setText("بندوّر على تحديث للمحرك…");
        new Thread(() -> {
            String msg;
            try {
                YoutubeDL.UpdateStatus st = YoutubeDL.getInstance().updateYoutubeDL(getApplicationContext(), YoutubeDL.UpdateChannel.STABLE.INSTANCE);
                Engine.version = YoutubeDL.getInstance().versionName(getApplicationContext());
                msg = st == YoutubeDL.UpdateStatus.DONE ? "المحرك اتحدّث · yt-dlp " + Engine.version : "المحرك محدّث خلاص · yt-dlp " + Engine.version;
            } catch (Throwable t) {
                msg = "التحديث مشتغلش: " + t.getMessage();
            }
            final String m = msg;
            ui.post(() -> engineLine.setText(m));
        }).start();
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                String url = firstUrl(text.toString());
                if (url != null) {
                    urlBox.setText(url);
                    fetchInfo();
                }
            }
        }
    }

    private static String firstUrl(String text) {
        String[] parts = text.split("\\s+");
        for (String p : parts) {
            if (p.startsWith("http://") || p.startsWith("https://")) return p;
        }
        return null;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void fetchInfo() {
        final String url = urlBox.getText().toString().trim();
        if (url.isEmpty()) {
            toast("الزق لينك الأول");
            return;
        }
        if (!Engine.ready) {
            toast("المحرك لسه بيجهز، استنى ثانية");
            return;
        }
        fetchBtn.setEnabled(false);
        status.setText("بنجيب بيانات الفيديو…");
        new Thread(() -> {
            try {
                YoutubeDLRequest req = new YoutubeDLRequest(url);
                req.addOption("--no-playlist");
                req.addOption("--skip-download");
                req.addOption("--no-warnings");
                VideoInfo info = YoutubeDL.getInstance().getInfo(req);
                final String title = info.getTitle() != null ? info.getTitle() : info.getFulltitle();
                final String subText = buildSub(info);
                final String thumbUrl = info.getThumbnail();
                final Bitmap bmp = thumbUrl != null ? loadBitmap(thumbUrl) : null;
                ui.post(() -> {
                    infoTitle.setText(title);
                    infoSub.setText(subText);
                    if (bmp != null) thumb.setImageBitmap(bmp);
                    infoCard.setVisibility(View.VISIBLE);
                    status.setText("");
                    fetchBtn.setEnabled(true);
                });
            } catch (Throwable t) {
                final String msg = t.getMessage() == null ? t.toString() : t.getMessage();
                ui.post(() -> {
                    status.setText("معرفتش أقرا اللينك: " + shorten(msg));
                    fetchBtn.setEnabled(true);
                });
            }
        }).start();
    }

    private static String shorten(String s) {
        String one = s.replace('\n', ' ').trim();
        return one.length() > 160 ? one.substring(0, 160) + "…" : one;
    }

    private static String buildSub(VideoInfo info) {
        StringBuilder sb = new StringBuilder();
        if (info.getUploader() != null && !info.getUploader().isEmpty()) sb.append(info.getUploader());
        int dur = info.getDuration();
        if (dur > 0) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(dur / 60).append(":").append(dur % 60 < 10 ? "0" + dur % 60 : String.valueOf(dur % 60));
        }
        if (info.getExtractor() != null && !info.getExtractor().isEmpty()) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(info.getExtractor());
        }
        return sb.toString();
    }

    private static Bitmap loadBitmap(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0");
            InputStream in = c.getInputStream();
            Bitmap b = BitmapFactory.decodeStream(in);
            in.close();
            c.disconnect();
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    private void startDownload() {
        if (busy) return;
        final String url = urlBox.getText().toString().trim();
        if (url.isEmpty()) {
            toast("الزق لينك الأول");
            return;
        }
        if (!Engine.ready) {
            toast("المحرك لسه بيجهز، استنى ثانية");
            return;
        }
        int id = qualities.getCheckedRadioButtonId();
        int index = Math.max(0, id - 1000);
        boolean audio = index >= VIDEO_LABELS.length;

        Intent i = new Intent(this, DlService.class);
        i.putExtra(DlService.EXTRA_URL, url);
        if (audio) {
            i.putExtra(DlService.EXTRA_AUDIO, true);
            i.putExtra(DlService.EXTRA_AUDIO_QUALITY, AUDIO_QUALITY[index - VIDEO_LABELS.length]);
        } else {
            i.putExtra(DlService.EXTRA_FORMAT, VIDEO_FORMATS[index]);
        }
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);

        busy = true;
        downloadBtn.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
        status.setText("بننزّل…");
    }

    @Override
    public void onProgress(int percent, String text) {
        ui.post(() -> {
            progress.setProgress(percent);
            status.setText("بننزّل · " + text);
        });
    }

    @Override
    public void onDone(List<String> paths) {
        ui.post(() -> {
            busy = false;
            downloadBtn.setEnabled(true);
            progress.setProgress(100);
            status.setText(paths.isEmpty() ? "خلصنا، بس مفيش ملف ظاهر في المجلد" : "خلصنا · الملف في المعرض (" + paths.size() + ")");
            toast("تم التنزيل");
        });
    }

    @Override
    public void onError(String message) {
        ui.post(() -> {
            busy = false;
            downloadBtn.setEnabled(true);
            progress.setVisibility(View.GONE);
            status.setText("مشتغلتش: " + shorten(message));
        });
    }
}
