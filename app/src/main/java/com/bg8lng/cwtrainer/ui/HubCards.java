package com.bg8lng.cwtrainer.ui;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.bg8lng.cwtrainer.R;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

/** Builds the responsive 1-column / 2-column grid of navigation cards. */
public final class HubCards {

    private HubCards() {
    }

    public static final class Spec {
        @DrawableRes
        public final int icon;
        @StringRes
        public final int title;
        @StringRes
        public final int description;
        public final View.OnClickListener click;

        public Spec(@DrawableRes int icon, @StringRes int title, @StringRes int description,
                    View.OnClickListener click) {
            this.icon = icon;
            this.title = title;
            this.description = description;
            this.click = click;
        }
    }

    public static boolean isWide(Context context) {
        return context.getResources().getConfiguration().screenWidthDp >= 840;
    }

    public static void bind(LinearLayout container, List<Spec> specs, boolean wide) {
        Context ctx = container.getContext();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        container.removeAllViews();
        float dp = ctx.getResources().getDisplayMetrics().density;
        int gap = Math.round(10 * dp);

        if (!wide) {
            for (Spec spec : specs) {
                MaterialCardView card = inflate(inflater, container);
                bindCard(card, spec);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = gap;
                container.addView(card, lp);
            }
            return;
        }

        int index = 0;
        while (index < specs.size()) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            for (int col = 0; col < 2; col++) {
                if (index < specs.size()) {
                    Spec spec = specs.get(index++);
                    MaterialCardView card = inflate(inflater, row);
                    bindCard(card, spec);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    lp.setMarginEnd(col == 0 ? gap / 2 : 0);
                    lp.setMarginStart(col == 1 ? gap / 2 : 0);
                    row.addView(card, lp);
                } else {
                    View placeholder = new View(ctx);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (col == 0) lp.setMarginEnd(gap / 2);
                    else lp.setMarginStart(gap / 2);
                    row.addView(placeholder, lp);
                }
            }
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = gap;
            container.addView(row, rowLp);
        }
    }

    private static MaterialCardView inflate(LayoutInflater inflater, LinearLayout parent) {
        return (MaterialCardView) inflater.inflate(R.layout.view_hub_card_template, parent, false);
    }

    private static void bindCard(MaterialCardView card, Spec spec) {
        ImageView icon = card.findViewById(R.id.hubIcon);
        TextView title = card.findViewById(R.id.hubTitle);
        TextView desc = card.findViewById(R.id.hubDesc);
        icon.setImageResource(spec.icon);
        title.setText(spec.title);
        desc.setText(spec.description);
        card.setOnClickListener(spec.click);
        card.setContentDescription(card.getContext().getString(spec.title));
    }
}
