package com.mango.pubserve;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Calendar;
import java.util.GregorianCalendar;

/** 입영일을 연·월·일 휠로 고르는 바텀시트. 고른 날의 0시를 requestKey 이름의 결과로 돌려준다. */
public class StartDateDialogFragment extends BottomSheetDialogFragment {
    private static final String ARG_REQUEST_KEY = "requestKey";
    private static final String ARG_INITIAL_MS = "initialMs";

    static void show(FragmentManager manager, String requestKey, long initialMs) {
        Bundle args = new Bundle();
        args.putString(ARG_REQUEST_KEY, requestKey);
        args.putLong(ARG_INITIAL_MS, initialMs);
        StartDateDialogFragment sheet = new StartDateDialogFragment();
        sheet.setArguments(args);
        sheet.show(manager, "startDate");
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_start_date, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        BottomSheetBehavior<?> behavior = ((BottomSheetDialog) requireDialog()).getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);

        String requestKey = requireArguments().getString(ARG_REQUEST_KEY);
        DatePicker picker = view.findViewById(R.id.startDatePicker);
        Calendar initial = Calendar.getInstance();
        initial.setTimeInMillis(requireArguments().getLong(ARG_INITIAL_MS));
        picker.updateDate(initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));

        view.findViewById(R.id.buttonApplyStartDate).setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putLong(requestKey, new GregorianCalendar(
                    picker.getYear(), picker.getMonth(), picker.getDayOfMonth()).getTimeInMillis());
            getParentFragmentManager().setFragmentResult(requestKey, result);
            dismiss();
        });
    }
}
