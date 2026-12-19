package com.mango.pubserve; // ← 패키지명 꼭 맞춰주세요

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

public class WebViewFragment extends Fragment {
    private static final String ARG_FILE_NAME = "file_name";

    public static WebViewFragment newInstance(String fileName) {
        WebViewFragment fragment = new WebViewFragment();
        Bundle args = new Bundle();
        args.putString(ARG_FILE_NAME, fileName);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        WebView webView = new WebView(requireContext());
        // 페이지가 뜨기 전 흰 화면이 번쩍이지 않게 한다
        webView.setBackgroundColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.background));
        webView.getSettings().setJavaScriptEnabled(false);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.getSettings().setAllowFileAccessFromFileURLs(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setBuiltInZoomControls(true);
        webView.getSettings().setDisplayZoomControls(false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            WebSettings settings = webView.getSettings();
            settings.setForceDark(WebSettings.FORCE_DARK_AUTO); // 또는 FORCE_DARK_ON
        }

        String fileName = getArguments().getString(ARG_FILE_NAME, "info.md");
        webView.loadDataWithBaseURL("file:///android_asset/", renderMarkdown(fileName), "text/html", "utf-8", null);

        ((MainActivity) requireActivity()).shrinkBarWhileScrolling(webView);
        return webView;
    }

    // assets의 md 파일을 common.css가 적용된 HTML로 바꾼다
    private String renderMarkdown(String fileName) {
        try (Reader reader = new InputStreamReader(
                requireContext().getAssets().open(fileName), StandardCharsets.UTF_8)) {
            String body = HtmlRenderer.builder().build().render(Parser.builder().build().parseReader(reader));
            return "<!DOCTYPE html><html lang=\"ko\"><head><meta charset=\"utf-8\"/>"
                    + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>"
                    + "<link rel=\"stylesheet\" href=\"common.css\"/><style>:root{"
                    + cssColor("background", R.color.background)
                    + cssColor("card", R.color.card_bg)
                    + cssColor("text", R.color.text_primary)
                    + cssColor("text-secondary", R.color.text_secondary)
                    + cssColor("divider", R.color.more)
                    + cssColor("notice", R.color.oneui_primaryContainer)
                    + "}</style></head><body>"
                    + body + "</body></html>";
        } catch (IOException e) {
            throw new IllegalStateException("앱에 포함된 " + fileName + " 파일을 읽을 수 없음", e);
        }
    }

    private String cssColor(String name, int colorRes) {
        int rgb = androidx.core.content.ContextCompat.getColor(requireContext(), colorRes) & 0xFFFFFF;
        return String.format("--%s:#%06X;", name, rgb);
    }
}
