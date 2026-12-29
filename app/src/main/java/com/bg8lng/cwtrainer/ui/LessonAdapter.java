package com.bg8lng.cwtrainer.ui;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Grid cells for the 40 Koch lessons. */
public class LessonAdapter extends RecyclerView.Adapter<LessonAdapter.VH> {

    public interface OnLessonClick {
        void onLessonClick(int lesson);
    }

    public static final class LessonItem {
        public final int lesson;
        public final int best;
        public final int attempts;
        public final boolean current;

        public LessonItem(int lesson, int best, int attempts, boolean current) {
            this.lesson = lesson;
            this.best = best;
            this.attempts = attempts;
            this.current = current;
        }
    }

    private final List<LessonItem> items = new ArrayList<>();
    private final OnLessonClick listener;

    public LessonAdapter(OnLessonClick listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<LessonItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).lesson;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_lesson, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        LessonItem item = items.get(position);
        Context ctx = holder.itemView.getContext();
        String newChars = KochCourse.spacedChars(KochCourse.newChars(item.lesson));
        holder.number.setText(String.format(Locale.US, "%02d", item.lesson));
        holder.chars.setText(newChars);

        String status;
        if (item.best >= KochCourse.PASS_PERCENT) {
            status = ctx.getString(R.string.format_best_percent, item.best);
        } else if (item.current) {
            status = ctx.getString(R.string.learn_status_current);
        } else if (item.best >= 0) {
            status = ctx.getString(R.string.format_best_percent, item.best);
        } else {
            status = ctx.getString(R.string.learn_lesson_not_practiced);
        }
        holder.status.setText(status);
        holder.itemView.setContentDescription(ctx.getString(R.string.learn_item_desc,
                item.lesson, KochCourse.activeChars(item.lesson)));

        int bg;
        int stroke;
        int textStrong;
        int textMuted;
        float strokeDp;
        if (item.best >= KochCourse.PASS_PERCENT) {
            bg = R.color.md_primary_container;
            stroke = R.color.md_primary;
            textStrong = R.color.md_on_primary_container;
            textMuted = R.color.md_on_primary_container;
            strokeDp = 1f;
        } else if (item.current) {
            bg = R.color.md_surface;
            stroke = R.color.md_primary;
            textStrong = R.color.md_primary;
            textMuted = R.color.md_on_surface_variant;
            strokeDp = 2f;
        } else {
            bg = R.color.md_surface;
            stroke = R.color.md_outline_soft;
            textStrong = R.color.md_on_surface;
            textMuted = R.color.md_on_surface_variant;
            strokeDp = 1f;
        }
        holder.card.setCardBackgroundColor(ContextCompat.getColor(ctx, bg));
        holder.card.setStrokeColor(ContextCompat.getColor(ctx, stroke));
        holder.card.setStrokeWidth(Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
                strokeDp, ctx.getResources().getDisplayMetrics())));
        holder.chars.setTextColor(ContextCompat.getColor(ctx, textStrong));
        holder.number.setTextColor(ContextCompat.getColor(ctx, textMuted));
        holder.status.setTextColor(ContextCompat.getColor(ctx, textMuted));
        holder.card.setOnClickListener(v -> listener.onLessonClick(item.lesson));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class VH extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView number;
        final TextView chars;
        final TextView status;

        VH(@NonNull View itemView) {
            super(itemView);
            card = (MaterialCardView) itemView;
            number = itemView.findViewById(R.id.lessonNumber);
            chars = itemView.findViewById(R.id.lessonChars);
            status = itemView.findViewById(R.id.lessonStatus);
        }
    }
}
