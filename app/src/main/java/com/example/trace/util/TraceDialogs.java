package com.example.trace.util;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trace.R;
import com.google.android.material.card.MaterialCardView;

public final class TraceDialogs {

    private TraceDialogs() {
    }

    public static Dialog showSheet(@NonNull Context context, @LayoutRes int contentLayoutId,
                                   @Nullable DialogConfigurator configurator) {
        View root = LayoutInflater.from(context).inflate(R.layout.dialog_sheet_container, null, false);
        MaterialCardView card = root.findViewById(R.id.dialogCard);
        ViewGroup container = root.findViewById(R.id.dialogContent);
        View content = LayoutInflater.from(context).inflate(contentLayoutId, container, true);

        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.setDimAmount(0.6f);
        }

        if (configurator != null) {
            configurator.configure(dialog, content);
        }

        dialog.show();
        return dialog;
    }

    public interface DialogConfigurator {
        void configure(Dialog dialog, View content);
    }
}
