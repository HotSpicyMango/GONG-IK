package com.mango.pubserve;

import androidx.appcompat.app.AppCompatDelegate;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import android.graphics.drawable.Drawable;
import android.os.Build;
import androidx.core.graphics.ColorUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;

import android.view.ViewOutlineProvider;

public class MainActivity extends AppCompatActivity {

    // 앱 공용 환경설정 이름(최초 실행 여부 등)
    private static final String PREFS = "app_prefs";
    // 최초 실행 여부 플래그 키
    private static final String PREF_FIRST_RUN = "first_run";
    private static final String PREF_SHOW_LOCKED_FIRST_YEAR_CARD = "show_locked_first_year_card";
    private static final long PROGRESS_UPDATE_INTERVAL_MS = 100L;

    // === 상단 날짜/진행률 UI 컴포넌트 ===
    private TextView textViewEnlistDate;

    private TextView textViewDischargeDate, textViewDischargeStatus, textViewDday, textViewDday2, textViewProgressPercent;
    private ProgressBar progressBar;

    // 사용자가 선택/복원한 입영일 (자정 기준)
    private Calendar enlistDate = null;
    // 입영일 + 21개월 - 1일로 계산된 전역일
    private Calendar dischargeDate = null;

    // === 진행률 갱신용 상태 ===
    private final Handler progressHandler = new Handler(Looper.getMainLooper());
    private boolean progressUpdatesRunning = false;
    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            if (!progressUpdatesRunning) return;

            updateProgress();
            if (enlistDate != null && dischargeDate != null) {
                progressHandler.postDelayed(this, PROGRESS_UPDATE_INTERVAL_MS);
            } else {
                progressUpdatesRunning = false;
            }
        }
    };
    private boolean isGuideShowing = false;
    // === 1년차 카드 제어용 UI 필드 ===
    private View card1Container;
    private Button buttonUse1;
    private MaterialButton buttonToggleFirstYearCard;
    private boolean showLockedFirstYearCard = false;
    // 카드가 향하는 표시 상태(애니메이션 진행 중 포함). null이면 아직 적용 전
    private Boolean firstYearCardVisible = null;

    /**
     * 연가/병가 시간을 일/시간/분 단위로 보관·연산하는 데이터 클래스
     * - 1일 = 8시간(480분) 기준으로 환산
     * - 입력 정규화 및 차감(subtract), 분 단위 변환 지원
     */
    public static class LeaveData {
        private int days;
        private int hours;
        private int minutes;

        // 1일 = 8시간(=480분) 기준으로 환산
        private static final int MINUTES_PER_HOUR = 60;
        private static final int HOURS_PER_DAY = 8;
        private static final int MINUTES_PER_DAY = HOURS_PER_DAY * MINUTES_PER_HOUR;

        public LeaveData(int days, int hours, int minutes) {
            this.days = days;
            this.hours = hours;
            this.minutes = minutes;
            normalize();
        }

        public LeaveData() {
            this(0, 0, 0);
        }

        public int getDays() {
            return days;
        }

        public int getHours() {
            return hours;
        }

        public int getMinutes() {
            return minutes;
        }

        public void set(int d, int h, int m) {
            this.days = d;
            this.hours = h;
            this.minutes = m;
            normalize();
        }

        // 큰 입력값에서도 넘치지 않도록 long으로 환산
        public static long toMinutes(int d, int h, int m) {
            return (long) d * MINUTES_PER_DAY + (long) h * MINUTES_PER_HOUR + m;
        }

        // 잔여량을 넘으면 차감하지 않고 false 반환
        public boolean subtract(long usedMinutes) {
            if (usedMinutes > toMinutes()) return false;
            fromMinutes((int) (toMinutes() - usedMinutes));
            return true;
        }

        public int toMinutes() {
            return days * MINUTES_PER_DAY + hours * MINUTES_PER_HOUR + minutes;
        }

        public void fromMinutes(int totalMinutes) {
            this.days = totalMinutes / MINUTES_PER_DAY;
            totalMinutes %= MINUTES_PER_DAY;
            this.hours = totalMinutes / MINUTES_PER_HOUR;
            this.minutes = totalMinutes % MINUTES_PER_HOUR;
        }

        // 분, 시간 단위를 초과 입력 시 상위 단위로 올림하여 일/시간/분을 정규화
        private void normalize() {
            if (minutes >= MINUTES_PER_HOUR) {
                hours += minutes / MINUTES_PER_HOUR;
                minutes %= MINUTES_PER_HOUR;
            }
            if (hours >= HOURS_PER_DAY) {
                days += hours / HOURS_PER_DAY;
                hours %= HOURS_PER_DAY;
            }
        }

        public String toDisplayString(String label) {
            return label + " : " + days + "일 " + hours + "시간 " + minutes + "분";
        }
    }

    // 연가 및 병가 데이터 변수
    private final LeaveData leave1Year = new LeaveData();
    private final LeaveData leave2Year = new LeaveData();
    private final LeaveData sickLeave = new LeaveData();
    private Snackbar undoSnackbar;
    private BottomSheetDialog leaveSheet;
    private View splash;

    // === 하단바 ===
    private BottomNavigationView bottomNavigation;
    private View bottomNavWrapper;
    private NavBarTouch navBarTouch;
    private final OnBackPressedCallback backToHome = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        }
    };

    // 복무기간 21개월 고정
    private final int SERVICE_MONTHS = 21;

    // 연가/병가 남은 시간 텍스트를 갱신하고 사용자에게 표시
    private void updateLeaveDisplay() {
        TextView remaining1Left = findViewById(R.id.remaining1_left);
        TextView remaining1Right = findViewById(R.id.remaining1_right);
        TextView remaining2Left = findViewById(R.id.remaining2_left);
        TextView remaining2Right = findViewById(R.id.remaining2_right);
        TextView remaining3Left = findViewById(R.id.remaining3_left);
        TextView remaining3Right = findViewById(R.id.remaining3_right);

        remaining1Left.setText(String.format(Locale.getDefault(),
                "%d일 %d시간 %d분",
                leave1Year.getDays(), leave1Year.getHours(), leave1Year.getMinutes()));
        remaining1Right.setText(" / 15일");

        remaining2Left.setText(String.format(Locale.getDefault(),
                "%d일 %d시간 %d분",
                leave2Year.getDays(), leave2Year.getHours(), leave2Year.getMinutes()));
        remaining2Right.setText(" / 13일");

        remaining3Left.setText(String.format(Locale.getDefault(),
                "%d일 %d시간 %d분",
                sickLeave.getDays(), sickLeave.getHours(), sickLeave.getMinutes()));
        remaining3Right.setText(" / 30일");
    }

    private void setMainContentView() {
        setContentView(R.layout.activity_main);
        bindViews();
    }

    private void bindViews() {
        textViewEnlistDate = findViewById(R.id.textViewDischargeDate2);
        textViewDischargeDate = findViewById(R.id.textViewDischargeDate);
        textViewDischargeStatus = findViewById(R.id.textViewDischargeStatus);
        textViewDday = findViewById(R.id.textViewDday);
        textViewDday2 = findViewById(R.id.dday_2);
        textViewProgressPercent = findViewById(R.id.textViewProgressPercent);

        progressBar = findViewById(R.id.progressBar);
        progressBar.setMax(10000);
        progressBar.setProgressDrawable(ContextCompat.getDrawable(this, R.drawable.progress_bar_rounded));

        card1Container = findViewById(R.id.card1_container);
        buttonUse1 = findViewById(R.id.buttonUse1);
        buttonToggleFirstYearCard = findViewById(R.id.buttonToggleFirstYearCard);
    }

    /**
     * 액티비티 초기화
     * 1) 시스템 다크/라이트 모드 적용
     * 2) 최초 실행 가이드 결과 수신
     * 3) View 바인딩
     * 4) 버튼 이벤트 연결
     * 저장값 복원과 진행률 갱신 시작은 onResume에서 처리
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        super.onCreate(savedInstanceState);
        setMainContentView();
        splash = findViewById(R.id.splash);
        // 회전·테마 변경으로 다시 만들어질 때는 재생하지 않는다
        if (savedInstanceState == null) playSplash();

        // 최초 실행/가이드 결과 리스너 등록
        getSupportFragmentManager().setFragmentResultListener(
                "startDateMs", this, (requestKey, bundle) -> {
                    long startDateMs = bundle.getLong("startDateMs", -1L);
                    if (startDateMs > 0) {
                        applyStartDate(startDateMs);
                    }
                });

        showLockedFirstYearCard = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getBoolean(PREF_SHOW_LOCKED_FIRST_YEAR_CARD, false);

        setupSystemBars();
        setupInfoPager();
        setupBottomNavigation();

        ProgressBar progress1 = findViewById(R.id.progress1);
        ProgressBar progress2 = findViewById(R.id.progress2);
        ProgressBar progress3 = findViewById(R.id.progress3);

        // 휴가 Progress 최대값
        progress1.setMax(15 * 480);
        progress2.setMax(13 * 480);
        progress3.setMax(30 * 480);

        // 버튼 이벤트 (저장값 복원은 onResume의 refreshFromPrefs에서 처리)

        findViewById(R.id.buttonMore).setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            menu.getMenu().add("입영일 변경").setOnMenuItemClickListener(item -> {
                showStartDateSheet();
                return true;
            });
            menu.getMenu().add("초기화").setOnMenuItemClickListener(item -> {
                showResetOptions();
                return true;
            });
            menu.show();
        });

        buttonUse1.setOnClickListener(v -> showLeaveSheet("1년차 연가", leave1Year, progress1));
        findViewById(R.id.buttonUse2).setOnClickListener(v -> showLeaveSheet("2년차 연가", leave2Year, progress2));
        findViewById(R.id.buttonUse3).setOnClickListener(v -> showLeaveSheet("병가", sickLeave, progress3));

        if (buttonToggleFirstYearCard != null) {
            buttonToggleFirstYearCard.setOnClickListener(v -> {
                showLockedFirstYearCard = !showLockedFirstYearCard;
                getSharedPreferences(PREFS, MODE_PRIVATE)
                        .edit()
                        .putBoolean(PREF_SHOW_LOCKED_FIRST_YEAR_CARD, showLockedFirstYearCard)
                        .apply();
                updateFirstYearLockUI();
            });
        }

    }

    // PUBSERVE 글자를 왼쪽부터 채우며 0~100%를 보여준 뒤 홈 화면으로 넘어간다
    private void playSplash() {
        View fill = findViewById(R.id.splashFill);
        TextView percent = findViewById(R.id.splashPercent);
        View info = findViewById(R.id.infoContent);
        fill.setClipBounds(new Rect());
        splash.setVisibility(View.VISIBLE);

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f).setDuration(1200);
        // 천천히 당겨지다 확 차오르고 끝에서 부드럽게 멈춘다
        animator.setInterpolator(new PathInterpolator(0.7f, 0f, 0.15f, 1f));
        animator.addUpdateListener(a -> {
            float fraction = (float) a.getAnimatedValue();
            fill.setClipBounds(new Rect(0, 0, Math.round(fill.getWidth() * fraction), fill.getHeight()));
            percent.setText(Math.round(fraction * 100) + "%");
            // 정보 화면은 처음 만들고 그릴 때 잠깐 멈추므로, 움직임이 거의 끝난 여기서 시작 화면 밑에 모든 문서를 미리 그려 둔다
            if (fraction >= 0.96f && info.getVisibility() == View.GONE) {
                ViewPager2 pager = findViewById(R.id.viewPager);
                pager.setOffscreenPageLimit(pager.getAdapter().getItemCount() - 1);
                info.setVisibility(View.VISIBLE);
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                info.setVisibility(View.INVISIBLE);
                splash.animate().alpha(0f).setDuration(120).withEndAction(() -> {
                    splash.setVisibility(View.GONE);
                    // 미뤄 둔 최초 실행 가이드를 띄운다. 화면을 벗어났으면 onResume이 처리
                    if (getLifecycle().getCurrentState() == Lifecycle.State.RESUMED) refreshFromPrefs();
                });
            }
        });
        splash.post(animator::start); // 글자 폭이 정해진 뒤 시작
    }

    // 사용한 휴가를 입력받는 바텀시트 표시
    private void showLeaveSheet(String title, LeaveData leave, ProgressBar bar) {
        if (leaveSheet != null && leaveSheet.isShowing()) return;

        leaveSheet = new BottomSheetDialog(this);
        leaveSheet.setContentView(R.layout.dialog_leave_input);
        leaveSheet.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        leaveSheet.getBehavior().setSkipCollapsed(true);
        leaveSheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        ((TextView) leaveSheet.findViewById(R.id.leaveSheetTitle)).setText(title + " 사용 기록");
        ((TextView) leaveSheet.findViewById(R.id.leaveSheetRemaining)).setText(String.format(Locale.getDefault(),
                "남은 휴가 %d일 %d시간 %d분", leave.getDays(), leave.getHours(), leave.getMinutes()));

        EditText days = leaveSheet.findViewById(R.id.editDays);
        EditText hours = leaveSheet.findViewById(R.id.editHours);
        EditText minutes = leaveSheet.findViewById(R.id.editMinutes);
        attachClearErrorOnChange(days, hours, minutes);

        leaveSheet.findViewById(R.id.buttonHalfDay).setOnClickListener(v -> {
            days.setText("");
            hours.setText("4");
            minutes.setText("");
        });
        leaveSheet.findViewById(R.id.buttonOneDay).setOnClickListener(v -> {
            days.setText("1");
            hours.setText("");
            minutes.setText("");
        });

        View apply = leaveSheet.findViewById(R.id.buttonApplyLeave);
        apply.setOnClickListener(v -> applyLeave(leave, bar, days, hours, minutes));
        minutes.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) return false;
            apply.performClick();
            return true;
        });
        leaveSheet.show();
    }

    // 입력한 만큼 휴가를 차감하고 실행 취소를 제공. 빈 입력이나 잔여량 초과면 차감하지 않음
    private void applyLeave(LeaveData leave, ProgressBar bar, EditText days, EditText hours, EditText minutes) {
        int before = leave.toMinutes();
        long used = LeaveData.toMinutes(parse(days), parse(hours), parse(minutes));
        if (used <= 0 || !leave.subtract(used)) {
            days.requestFocus();
            days.setError(used <= 0 ? "사용한 휴가를 입력하세요" : "남은 휴가보다 많습니다");
            return;
        }
        leaveSheet.dismiss();
        showLeaveChange(leave, bar);

        LeaveData usedLeave = new LeaveData(0, 0, (int) used);
        undoSnackbar = Snackbar.make(bar, String.format(Locale.getDefault(), "%d일 %d시간 %d분 차감됨",
                        usedLeave.getDays(), usedLeave.getHours(), usedLeave.getMinutes()), 5000)
                .setAnchorView(bottomNavWrapper)
                .setAction("실행 취소", v -> {
                    leave.fromMinutes(before);
                    showLeaveChange(leave, bar);
                });
        undoSnackbar.show();
    }

    private void showLeaveChange(LeaveData leave, ProgressBar bar) {
        updateLeaveDisplay();
        // setProgress(값, true)는 80ms로 고정돼 거의 보이지 않아 직접 애니메이션
        ObjectAnimator.ofInt(bar, "progress", leave.toMinutes()).setDuration(350).start();
        saveLeaveToPrefs();
    }

    // 초기화나 화면 이동 뒤에 예전 값으로 되돌리지 않도록 실행 취소를 닫음
    private void dismissUndo() {
        if (undoSnackbar != null) undoSnackbar.dismiss();
    }

    private void showResetOptions() {
        dismissUndo();
        View resetView = getLayoutInflater().inflate(R.layout.dialog_reset_options, null);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(MainActivity.this)
                .setView(resetView)
                .create();

        resetView.findViewById(R.id.optionResetLeave).setOnClickListener(v -> {
            dialog.dismiss();
            confirmReset("연가/병가를 초기화할까요?",
                    "남은 연가와 병가가 기본값으로 돌아가며 되돌릴 수 없습니다.",
                    "초기화", this::resetLeave);
        });

        resetView.findViewById(R.id.optionResetAll).setOnClickListener(v -> {
            dialog.dismiss();
            confirmReset("정말 모두 지울까요?",
                    "입영일, 전역일, 휴가 기록이 모두 삭제되며 되돌릴 수 없습니다.",
                    "모두 지우기", () -> {
                        resetDischarge();
                        resetLeave();
                        getSharedPreferences(PREFS, MODE_PRIVATE)
                                .edit().putBoolean(PREF_FIRST_RUN, true).apply();
                        showGuideFlow();
                    });
        });

        resetView.findViewById(R.id.buttonResetCancel).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void confirmReset(String title, String message, String button, Runnable reset) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("취소", null)
                .setPositiveButton(button, (d, which) -> reset.run())
                .show()
                .getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.button_reset));
    }

    // 화면을 시스템 바 뒤까지 그리고, 위는 루트 여백, 아래는 하단바 여백으로 피한다
    private void setupSystemBars() {
        int background = ContextCompat.getColor(this, R.color.background);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        boolean light = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_NO;
        WindowInsetsControllerCompat controller =
                new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);

        bottomNavWrapper = findViewById(R.id.bottomNavWrapper);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (root, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            root.setPadding(bars.left, bars.top, bars.right, 0);
            bottomNavWrapper.setPadding(bottomNavWrapper.getPaddingLeft(), 0,
                    bottomNavWrapper.getPaddingRight(), dp(6) + bars.bottom);
            return insets;
        });

        // 마지막 카드가 떠 있는 하단바에 가리지 않도록 바 높이만큼 아래 여백을 준다
        View home = findViewById(R.id.mainLinearLayout);
        bottomNavWrapper.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot) {
                v.post(() -> home.setPadding(home.getPaddingLeft(), home.getPaddingTop(),
                        home.getPaddingRight(), dp(20) + v.getHeight()));
            }
        });
    }

    private void setupInfoPager() {
        ViewPager2 pager = findViewById(R.id.viewPager);
        pager.setUserInputEnabled(false);
        pager.setAdapter(new GuidePagerAdapter(this));
        String[] titles = {"연가", "병가", "공가", "청원", "특별", "정보"};
        TabLayout tabs = findViewById(R.id.tabLayout);
        new TabLayoutMediator(tabs, pager,
                (tab, position) -> tab.setText(titles[position])).attach();
        TabScrubber.attach(tabs);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                navBarTouch.grow();
            }
        });
    }

    private void setupBottomNavigation() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        bottomNavigation.setItemActiveIndicatorEnabled(false);
        bottomNavigation.setItemRippleColor(null); // 눌림은 NavBarTouch의 확대로 보여 준다
        // 시스템 바 여백은 bottomNavWrapper가 처리하므로 바 자체는 늘리지 않는다
        ViewCompat.setOnApplyWindowInsetsListener(bottomNavigation, (v, insets) -> insets);

        NavSelectionIndicator indicator = new NavSelectionIndicator(bottomNavigation,
                ContextCompat.getColor(this, R.color.oneui_primaryContainer), dp(40), dp(4));
        indicator.attach();

        BlurView pill = findViewById(R.id.bottomNavPill);
        // API 31 미만은 블러 없이 반투명 배경(drawable/bg_bottom_nav)만 쓴다
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BlurTarget target = findViewById(R.id.blurTarget);
            pill.setupWith(target).setFrameClearDrawable(target.getBackground()).setBlurRadius(20f);
        }
        navBarTouch = new NavBarTouch(pill, bottomNavigation, indicator);
        shrinkBarWhileScrolling(findViewById(R.id.homeContent));

        getOnBackPressedDispatcher().addCallback(this, backToHome);
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() != bottomNavigation.getSelectedItemId()) {
                bottomNavigation.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                dismissUndo();
            }
            showTab(item.getItemId());
            return true;
        });
    }

    void shrinkBarWhileScrolling(View content) {
        content.setOnScrollChangeListener(
                (v, x, y, oldX, oldY) -> navBarTouch.onContentScrolled(v, y - oldY));
    }

    private void showTab(int itemId) {
        navBarTouch.grow();
        boolean info = itemId == R.id.nav_info;
        findViewById(R.id.homeContent).setVisibility(info ? View.GONE : View.VISIBLE);
        findViewById(R.id.infoContent).setVisibility(info ? View.VISIBLE : View.GONE);
        backToHome.setEnabled(info);
    }

    // 회전·테마 변경 뒤 하단바 선택은 복원되지만 리스너는 불리지 않으므로 화면을 맞춘다
    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        showTab(bottomNavigation.getSelectedItemId());
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (splash.getVisibility() == View.VISIBLE) return true;
        if (navBarTouch.onTouch(event, super::dispatchTouchEvent)) return true;
        return super.dispatchTouchEvent(event);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // 앱을 열거나 돌아올 때마다 저장값을 화면에 반영
    @Override
    protected void onResume() {
        super.onResume();
        refreshFromPrefs();
    }

    // 저장된 날짜/휴가 값을 복원해 화면에 반영하고, 입영일이 없는 최초 상태면 가이드 표시
    private void refreshFromPrefs() {
        SharedPreferences prefs = getSharedPreferences("myPrefs", MODE_PRIVATE);

        leave1Year.set(
                prefs.getInt("leave1_days", 15),
                prefs.getInt("leave1_hours", 0),
                prefs.getInt("leave1_minutes", 0)
        );
        leave2Year.set(
                prefs.getInt("leave2_days", 13),
                prefs.getInt("leave2_hours", 0),
                prefs.getInt("leave2_minutes", 0)
        );
        sickLeave.set(
                prefs.getInt("sick_days", 30),
                prefs.getInt("sick_hours", 0),
                prefs.getInt("sick_minutes", 0)
        );
        updateLeaveDisplay();
        updateLeaveProgress();

        if (!prefs.contains("enlistMillis")) {
            clearDischargeDisplay();
            if (splash.getVisibility() != View.VISIBLE
                    && getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(PREF_FIRST_RUN, true)) {
                showGuideFlow();
            }
            return;
        }

        enlistDate = Calendar.getInstance();
        enlistDate.setTimeInMillis(prefs.getLong("enlistMillis", 0));
        if (prefs.contains("dischargeMillis")) {
            dischargeDate = Calendar.getInstance();
            dischargeDate.setTimeInMillis(prefs.getLong("dischargeMillis", 0));
        } else {
            dischargeDate = (Calendar) enlistDate.clone();
            dischargeDate.add(Calendar.MONTH, SERVICE_MONTHS);
            dischargeDate.add(Calendar.DAY_OF_MONTH, -1);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy년 MM월 dd일", Locale.getDefault());
        textViewEnlistDate.setText(sdf.format(enlistDate.getTime()));
        textViewDischargeDate.setText(" ~ " + sdf.format(dischargeDate.getTime()));
        startProgressUpdates();
    }

    private void updateLeaveProgress() {
        ((ProgressBar) findViewById(R.id.progress1)).setProgress(leave1Year.toMinutes());
        ((ProgressBar) findViewById(R.id.progress2)).setProgress(leave2Year.toMinutes());
        ((ProgressBar) findViewById(R.id.progress3)).setProgress(sickLeave.toMinutes());
    }

    private void startProgressUpdates() {
        if (progressUpdatesRunning) return;
        progressUpdatesRunning = true;
        progressHandler.removeCallbacks(progressRunnable);
        progressRunnable.run();
    }

    private void stopProgressUpdates() {
        progressUpdatesRunning = false;
        progressHandler.removeCallbacks(progressRunnable);
    }

    private void setDdayDetailText(String text) {
        if (textViewDday2 != null) {
            textViewDday2.setText(text);
        }
    }

    private void updateDischargeStatusText() {
        if (textViewDischargeStatus == null) return;

        boolean discharged = dischargeDate != null
                && System.currentTimeMillis() >= dischargeDate.getTimeInMillis();
        textViewDischargeStatus.setVisibility(discharged ? View.VISIBLE : View.GONE);
    }

    // 입영/전역일 및 진행률 UI를 초기 상태로 되돌리고 저장값을 제거
    private void resetDischarge() {
        clearDischargeDisplay();
        clearEnlistDischargeFromPrefs();
    }

    // 입영/전역일이 없는 상태로 화면을 비우고 진행률 갱신 중지
    private void clearDischargeDisplay() {
        enlistDate = null;
        dischargeDate = null;
        textViewEnlistDate.setText("");
        textViewDischargeDate.setText(" ~ ");
        textViewDday.setText("D - ");
        setDdayDetailText("");
        textViewProgressPercent.setText("0%");
        progressBar.setProgress(0);
        updateDischargeStatusText();
        updateFirstYearLockUI();
        stopProgressUpdates();
    }

    // 연가/병가를 기본치(1년차 15일, 2년차 13일, 병가 30일)로 재설정하고 저장
    private void resetLeave() {
        leave1Year.set(15, 0, 0);
        leave2Year.set(13, 0, 0);
        sickLeave.set(30, 0, 0);
        updateLeaveDisplay();
        updateLeaveProgress();
        saveLeaveToPrefs();
        updateFirstYearLockUI();
    }


    // EditText 문자열을 정수로 안전 파싱(빈값은 0, int 범위를 넘으면 최댓값)
    private int parse(EditText editText) {
        String str = editText.getText().toString().trim();
        if (str.isEmpty()) return 0;
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    // 사용자가 입력을 수정할 때 각 EditText의 에러 메시지를 즉시 해제
    private void attachClearErrorOnChange(EditText... edits) {
        for (EditText e : edits) {
            e.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) { e.setError(null); }
                @Override public void afterTextChanged(android.text.Editable s) {}
            });
        }
    }

    // 1년차 연가 사용 가능 여부 계산(입영 1주년 전날까지 사용 가능, 1주년 당일 00:00부터 잠금)
    private boolean isFirstYearLocked() {
        if (enlistDate == null) return false; // 입영일 미설정이면 잠그지 않음
        return System.currentTimeMillis() >= firstYearLockStart(enlistDate).getTimeInMillis();
    }

    static Calendar firstYearLockStart(Calendar enlistDate) {
        Calendar lockStart = (Calendar) enlistDate.clone();
        // add()는 2월 29일을 2월 28일로 당겨 하루 일찍 잠그므로, 3월 1일로 넘어가는 set() 사용
        lockStart.set(Calendar.YEAR, enlistDate.get(Calendar.YEAR) + 1);
        return lockStart;
    }

    // 잠금 시 1년차 연가의 사용 기록 버튼과 카드를 숨김
    private void updateFirstYearLockUI() {
        boolean locked = isFirstYearLocked();

        if (buttonToggleFirstYearCard != null) {
            buttonToggleFirstYearCard.setVisibility(locked ? View.VISIBLE : View.GONE);
            if (showLockedFirstYearCard) {
                buttonToggleFirstYearCard.setText("1년차 연가 숨기기");
                buttonToggleFirstYearCard.setIconResource(R.drawable.ic_visibility_off);
            } else {
                buttonToggleFirstYearCard.setText("1년차 연가 보이기");
                buttonToggleFirstYearCard.setIconResource(R.drawable.ic_visibility);
            }
        }

        if (card1Container != null) {
            setFirstYearCardVisible(!locked || showLockedFirstYearCard);
        }

        if (buttonUse1 != null) { buttonUse1.setVisibility(locked ? View.GONE : View.VISIBLE); }
    }

    private void setFirstYearCardVisible(boolean visible) {
        if (card1Container == null) return;
        // 100ms마다 호출되므로, 이미 같은 상태로 전환 중이면 애니메이션을 다시 시작하지 않음
        if (firstYearCardVisible != null && firstYearCardVisible == visible) return;
        boolean initial = firstYearCardVisible == null;
        firstYearCardVisible = visible;

        if (!initial) {
            // 카드가 나타나고 사라지는 동안 아래 카드들도 함께 미끄러진다
            TransitionManager.beginDelayedTransition(findViewById(R.id.mainLinearLayout), new TransitionSet()
                    .addTransition(new ChangeBounds().setDuration(320L))
                    .addTransition(new Fade().addTarget(card1Container).setDuration(visible ? 320L : 160L))
                    .setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f)));
        }
        card1Container.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    // 결과는 onCreate의 "startDateMs" 리스너가 받아 휴가 기록은 두고 입영일·전역일만 바꾼다
    private void showStartDateSheet() {
        StartDateDialogFragment.show(getSupportFragmentManager(), "startDateMs",
                enlistDate != null ? enlistDate.getTimeInMillis() : System.currentTimeMillis());
    }

    private long getStartOfNextDayMillis(Calendar date) {
        Calendar nextDay = (Calendar) date.clone();
        nextDay.set(Calendar.HOUR_OF_DAY, 0);
        nextDay.set(Calendar.MINUTE, 0);
        nextDay.set(Calendar.SECOND, 0);
        nextDay.set(Calendar.MILLISECOND, 0);
        nextDay.add(Calendar.DAY_OF_MONTH, 1);
        return nextDay.getTimeInMillis();
    }

    // 현재 시각 기준 D-day(잔여일)와 진행률(%)을 계산하여 프로그레스바/텍스트 업데이트
    private void updateProgress() {
        if (enlistDate == null || dischargeDate == null) {
            textViewDday.setText("D -");
            setDdayDetailText("");
            textViewProgressPercent.setText("0%");
            progressBar.setProgress(0);
            updateDischargeStatusText();
            return;
        }

        long nowMillis = System.currentTimeMillis();
        long enlistMillis = enlistDate.getTimeInMillis();
        long dischargeMillis = dischargeDate.getTimeInMillis();
        long dischargeDayEndMillis = getStartOfNextDayMillis(dischargeDate);
        updateDischargeStatusText();

        if (nowMillis < enlistMillis) {
            textViewDday.setText("입대 전");
            setDdayDetailText("");
            textViewProgressPercent.setText("0%");
            progressBar.setProgress(0);
        } else if (nowMillis >= dischargeDayEndMillis) {
            long diffMillis = nowMillis - dischargeMillis;
            long diffDays = (long) Math.floor((double) diffMillis / (24 * 60 * 60 * 1000));

            // --- 달력 기준 경과 개월/일 계산 ---
            Calendar today = Calendar.getInstance();
            Calendar discharge = (Calendar) dischargeDate.clone();

            int years = today.get(Calendar.YEAR) - discharge.get(Calendar.YEAR);
            int months = today.get(Calendar.MONTH) - discharge.get(Calendar.MONTH);
            int days = today.get(Calendar.DAY_OF_MONTH) - discharge.get(Calendar.DAY_OF_MONTH);

            // 일수 보정
            if (days < 0) {
                months--;
                Calendar temp = (Calendar) today.clone();
                temp.add(Calendar.MONTH, -1);
                int lastDayOfMonth = temp.getActualMaximum(Calendar.DAY_OF_MONTH);
                days += lastDayOfMonth;
            }

            // 월수 보정
            if (months < 0) {
                years--;
                months += 12;
            }

            String ddayText = String.format(Locale.getDefault(), "+%d일", diffDays);
            String remainText;
            if (years > 0) {
                remainText = String.format(Locale.getDefault(), "+%d년 %d개월 %d일", years, months, days);
            } else if (months > 0) {
                remainText = String.format(Locale.getDefault(), "+%d개월 %d일", months, days);
            } else {
                remainText = String.format(Locale.getDefault(), "+%d일", days);
            }

            textViewDday.setText(ddayText);
            setDdayDetailText(remainText);

            // 퍼센트는 100% 이상으로 표시 (프로그레스바는 100% 고정)
            double progress = (double) (nowMillis - enlistMillis) / (dischargeMillis - enlistMillis);
            String percentStr = String.format(Locale.getDefault(), "%.7f%%", progress * 100);
            textViewProgressPercent.setText(percentStr);

            progressBar.setProgress(progressBar.getMax());
        } else {
            long diffMillis = dischargeMillis - nowMillis;
            long diffDays = (long) Math.ceil((double) diffMillis / (24 * 60 * 60 * 1000));

            // --- 달력 기준 남은 개월/일 계산 ---
            Calendar today = Calendar.getInstance();
            Calendar discharge = (Calendar) dischargeDate.clone();

            int years = discharge.get(Calendar.YEAR) - today.get(Calendar.YEAR);
            int months = discharge.get(Calendar.MONTH) - today.get(Calendar.MONTH);
            int days = discharge.get(Calendar.DAY_OF_MONTH) - today.get(Calendar.DAY_OF_MONTH);

            // 일수 보정 (음수가 나오면 전 달에서 빌려옴)
            if (days < 0) {
                months--;
                // 오늘 달의 마지막 날 구하기
                Calendar temp = (Calendar) today.clone();
                temp.add(Calendar.MONTH, 1);
                temp.set(Calendar.DAY_OF_MONTH, 1);
                temp.add(Calendar.DAY_OF_MONTH, -1);
                int lastDayOfMonth = temp.get(Calendar.DAY_OF_MONTH);

                days += lastDayOfMonth;
            }

            // 월수 보정 (음수가 나오면 연도에서 빌려옴)
            if (months < 0) {
                years--;
                months += 12;
            }

            // 최종 문자열 조합
            String ddayText = String.format(Locale.getDefault(), "D-%d", diffDays);
            String remainText;
            if (years > 0) {
                remainText = String.format(Locale.getDefault(), "%d년 %d개월 %d일", years, months, days);
            } else if (months > 0) {
                remainText = String.format(Locale.getDefault(), "%d개월 %d일", months, days);
            } else {
                remainText = String.format(Locale.getDefault(), "%d일", days);
            }
            textViewDday.setText(ddayText);
            setDdayDetailText(remainText);

            long elapsedMillis = nowMillis - enlistMillis;
            double progress = (double) elapsedMillis / (dischargeMillis - enlistMillis);
            if (progress < 0) progress = 0;
            if (progress > 1) progress = 1;

            int progressValue = (int) (progress * progressBar.getMax());
            progressBar.setProgress(progressValue);

            String percentStr = String.format(Locale.getDefault(), "%.7f%%", progress * 100);
            textViewProgressPercent.setText(percentStr);
        }
        updateFirstYearLockUI();
    }

    // ── 헬퍼: 입영/전역일 저장 ─────────────────────────────
    private void saveEnlistDischargeToPrefs() {
        SharedPreferences prefs = getSharedPreferences("myPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        // 입영일이 설정되어 있으면 밀리초로 영구 저장, 없으면 키 제거
        if (enlistDate != null) {
            editor.putLong("enlistMillis", enlistDate.getTimeInMillis());
        } else {
            editor.remove("enlistMillis");
        }
        if (dischargeDate != null) {
            editor.putLong("dischargeMillis", dischargeDate.getTimeInMillis());
        } else {
            editor.remove("dischargeMillis");
        }
        editor.apply();
    }

    // 저장소에서 입영/전역일 키를 제거(초기화 시 사용)
    // ── 헬퍼: 입영/전역일 키 제거 ───────────────────────────
    private void clearEnlistDischargeFromPrefs() {
        SharedPreferences prefs = getSharedPreferences("myPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove("enlistMillis");
        editor.remove("dischargeMillis");
        editor.apply();
    }

    // 연가/병가 남은 일·시간·분 값을 SharedPreferences에 저장
    // ── 헬퍼: 휴가(연가/병가) 저장 ───────────────────────────
    private void saveLeaveToPrefs() {
        SharedPreferences prefs = getSharedPreferences("myPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        editor.putInt("leave1_days", leave1Year.getDays());
        editor.putInt("leave1_hours", leave1Year.getHours());
        editor.putInt("leave1_minutes", leave1Year.getMinutes());

        editor.putInt("leave2_days", leave2Year.getDays());
        editor.putInt("leave2_hours", leave2Year.getHours());
        editor.putInt("leave2_minutes", leave2Year.getMinutes());

        editor.putInt("sick_days", sickLeave.getDays());
        editor.putInt("sick_hours", sickLeave.getHours());
        editor.putInt("sick_minutes", sickLeave.getMinutes());

        editor.apply();
    }

    // 백그라운드 전환 시 현재 상태 저장 및 진행률 콜백 해제
    @Override
    protected void onPause() {
        super.onPause();
        dismissUndo();

        saveEnlistDischargeToPrefs();
        saveLeaveToPrefs();

        stopProgressUpdates();
    }


    // 액티비티 종료 시 진행률 콜백 정리
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (leaveSheet != null) leaveSheet.dismiss();
        stopProgressUpdates();
    }

    // 최초 실행 가이드(바텀시트) 표시 및 실패 시 날짜 선택으로 폴백
    private void showGuideFlow() {
        // 중복 띄우기 방지: 이미 표시 중이면 return
        if (isGuideShowing) return;
        if (getSupportFragmentManager().findFragmentByTag("guide") != null) return;

        isGuideShowing = true;
        try {
            new GuideBottomSheetDialogFragment().show(getSupportFragmentManager(), "guide");
        } catch (Throwable t) {
            // 표시 실패 시 플래그 해제 후 폴백
            isGuideShowing = false;
            showStartDateSheet();
            return;
        }

        // 가이드가 닫힐 때 플래그 해제
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
            new FragmentManager.FragmentLifecycleCallbacks() {
                @Override
                public void onFragmentDestroyed(FragmentManager fm, Fragment f) {
                    if (f instanceof GuideBottomSheetDialogFragment) {
                        isGuideShowing = false;
                        fm.unregisterFragmentLifecycleCallbacks(this);
                    }
                }
            }, false
        );
    }

    // 가이드/다이얼로그에서 받은 입영일을 적용하고 전역일 계산 후 UI·저장 갱신
    private void applyStartDate(long startDateMs) {
        Calendar picked = Calendar.getInstance();
        picked.setTimeInMillis(startDateMs);
        picked.set(Calendar.HOUR_OF_DAY, 0);
        picked.set(Calendar.MINUTE, 0);
        picked.set(Calendar.SECOND, 0);
        picked.set(Calendar.MILLISECOND, 0);

        enlistDate = (Calendar) picked.clone();
        dischargeDate = (Calendar) picked.clone();
        dischargeDate.add(Calendar.MONTH, SERVICE_MONTHS);
        dischargeDate.add(Calendar.DAY_OF_MONTH, -1);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy년 MM월 dd일", Locale.getDefault());
        textViewEnlistDate.setText(sdf.format(enlistDate.getTime()));
        textViewDischargeDate.setText(" ~ " + sdf.format(dischargeDate.getTime()));

        updateProgress();
        updateFirstYearLockUI();
        stopProgressUpdates();
        startProgressUpdates();

        saveEnlistDischargeToPrefs();
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit().putBoolean(PREF_FIRST_RUN, false).apply();
    }
}
