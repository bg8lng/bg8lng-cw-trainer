package com.bg8lng.cwtrainer.ui;

import android.os.Bundle;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.core.MorseTable;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** Reference table of Morse characters with tap-to-listen. */
public class CharacterTableActivity extends BaseCwActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_character_table);
        toolbar = findViewById(R.id.toolbar);
        setupSettingsToolbar(toolbar, getString(R.string.table_title));
        ChipGroup filter = findViewById(R.id.tableFilter);
        RecyclerView recycler = findViewById(R.id.charRecycler);

        List<MorseCharAdapter.Entry> entries = new ArrayList<>();
        for (Character c : MorseTable.allCharacters()) {
            String category = MorseTable.LETTERS.indexOf(c) >= 0 ? "letters"
                    : (MorseTable.FIGURES.indexOf(c) >= 0 ? "figures" : "punct");
            entries.add(new MorseCharAdapter.Entry(c, MorseTable.pattern(c), category));
        }
        MorseCharAdapter adapter = new MorseCharAdapter(c -> playPreview(String.valueOf(c), 60));
        adapter.setAll(entries);
        int columns = Math.max(2, getResources().getInteger(R.integer.char_columns));
        recycler.setLayoutManager(new GridLayoutManager(this, columns));
        recycler.setAdapter(adapter);

        filter.check(R.id.chipFilterAll);
        filter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            String filterName;
            if (id == R.id.chipFilterLetters) filterName = "letters";
            else if (id == R.id.chipFilterFigures) filterName = "figures";
            else if (id == R.id.chipFilterPunct) filterName = "punct";
            else filterName = "all";
            adapter.setFilter(filterName);
        });
    }
}
