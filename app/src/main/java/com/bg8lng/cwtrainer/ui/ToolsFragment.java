package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bg8lng.cwtrainer.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Text-to-CW, character table, settings and about. */
public class ToolsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tools, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LinearLayout container = view.findViewById(R.id.toolsCardsContainer);
        List<HubCards.Spec> specs = new ArrayList<>();
        specs.add(new HubCards.Spec(R.drawable.ic_volume_up, R.string.tools_text2cw_title,
                R.string.tools_text2cw_desc,
                v -> startActivity(new Intent(requireContext(), Text2CwActivity.class))));
        specs.add(new HubCards.Spec(R.drawable.ic_school, R.string.tools_table_title,
                R.string.tools_table_desc,
                v -> startActivity(new Intent(requireContext(), CharacterTableActivity.class))));
        specs.add(new HubCards.Spec(R.drawable.ic_tune, R.string.tools_settings_title,
                R.string.tools_settings_desc,
                v -> startActivity(new Intent(requireContext(), SettingsActivity.class))));
        specs.add(new HubCards.Spec(R.drawable.ic_info, R.string.tools_about_title,
                R.string.tools_about_desc, v -> showAbout()));
        HubCards.bind(container, specs, HubCards.isWide(requireContext()));
    }

    private void showAbout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tools_about_title)
                .setMessage(R.string.tools_about_body)
                .setPositiveButton(R.string.common_done, null)
                .show();
    }
}
