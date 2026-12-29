package com.bg8lng.cwtrainer.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bg8lng.cwtrainer.R;

import java.util.ArrayList;
import java.util.List;

/** Grid of Morse characters; tapping a cell plays the character. */
public class MorseCharAdapter extends RecyclerView.Adapter<MorseCharAdapter.VH> {

    public interface OnCharClick {
        void onCharClick(char c);
    }

    public static final class Entry {
        public final char ch;
        public final String code;
        public final String category;

        public Entry(char ch, String code, String category) {
            this.ch = ch;
            this.code = code;
            this.category = category;
        }
    }

    private final List<Entry> all = new ArrayList<>();
    private final List<Entry> shown = new ArrayList<>();
    private final OnCharClick listener;
    private String filter = "all";

    public MorseCharAdapter(OnCharClick listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void setAll(List<Entry> entries) {
        all.clear();
        all.addAll(entries);
        applyFilter();
    }

    public void setFilter(String filter) {
        this.filter = filter == null ? "all" : filter;
        applyFilter();
    }

    private void applyFilter() {
        shown.clear();
        for (Entry e : all) {
            if ("all".equals(filter) || e.category.equals(filter)) shown.add(e);
        }
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return shown.get(position).ch;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_morse_char, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Entry e = shown.get(position);
        holder.symbol.setText(String.valueOf(e.ch));
        holder.code.setText(e.code);
        holder.itemView.setContentDescription(holder.itemView.getContext().getString(
                R.string.table_item_desc, String.valueOf(e.ch), e.code));
        holder.itemView.setOnClickListener(v -> listener.onCharClick(e.ch));
    }

    @Override
    public int getItemCount() {
        return shown.size();
    }

    static final class VH extends RecyclerView.ViewHolder {
        final TextView symbol;
        final TextView code;

        VH(@NonNull View itemView) {
            super(itemView);
            symbol = itemView.findViewById(R.id.charSymbol);
            code = itemView.findViewById(R.id.charCode);
        }
    }
}
