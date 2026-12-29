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

import java.util.ArrayList;
import java.util.List;

/** Hub for the five training modes. */
public class TrainFragment extends Fragment {

    private LinearLayout cardsContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_train, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        cardsContainer = view.findViewById(R.id.trainCardsContainer);
        List<HubCards.Spec> specs = new ArrayList<>();
        specs.add(new HubCards.Spec(R.drawable.ic_qso, R.string.train_qso_title,
                R.string.train_qso_desc, v -> startActivity(new Intent(requireContext(), QsoSimulationActivity.class))));
        specs.add(new HubCards.Spec(R.drawable.ic_headset, R.string.train_mm_title,
                R.string.train_mm_desc, v -> startActivity(new Intent(requireContext(), MorseMachineActivity.class))));
        specs.add(new HubCards.Spec(R.drawable.ic_timer, R.string.train_groups_title,
                R.string.train_groups_desc, v -> {
                    Intent i = new Intent(requireContext(), CopyPracticeActivity.class);
                    i.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_GROUPS);
                    startActivity(i);
                }));
        specs.add(new HubCards.Spec(R.drawable.ic_school, R.string.train_words_title,
                R.string.train_words_desc, v -> {
                    Intent i = new Intent(requireContext(), DictationActivity.class);
                    i.putExtra(DictationActivity.EXTRA_KIND, DictationActivity.KIND_WORDS);
                    startActivity(i);
                }));
        specs.add(new HubCards.Spec(R.drawable.ic_volume_up, R.string.train_callsigns_title,
                R.string.train_callsigns_desc, v -> {
                    Intent i = new Intent(requireContext(), DictationActivity.class);
                    i.putExtra(DictationActivity.EXTRA_KIND, DictationActivity.KIND_CALLSIGNS);
                    startActivity(i);
                }));
        specs.add(new HubCards.Spec(R.drawable.ic_copy, R.string.train_plain_title,
                R.string.train_plain_desc, v -> {
                    Intent i = new Intent(requireContext(), CopyPracticeActivity.class);
                    i.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_PLAIN);
                    startActivity(i);
                }));
        HubCards.bind(cardsContainer, specs, HubCards.isWide(requireContext()));
    }
}
