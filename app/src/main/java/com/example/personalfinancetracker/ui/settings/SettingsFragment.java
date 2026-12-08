package com.example.personalfinancetracker.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.personalfinancetracker.R;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_settings,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        SwitchMaterial switchSort =
                view.findViewById(R.id.switchSortCategories);

        boolean sortAz =
                SettingsPreferences.isCategorySortAz(requireContext());

        switchSort.setChecked(sortAz);

        switchSort.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    SettingsPreferences.setCategorySortAz(
                            requireContext(),
                            isChecked
                    );

                    Toast.makeText(
                            requireContext(),
                            isChecked
                                    ? "Đã bật sắp xếp A–Z"
                                    : "Đã tắt sắp xếp A–Z",
                            Toast.LENGTH_SHORT
                    ).show();
                }
        );
    }
}
