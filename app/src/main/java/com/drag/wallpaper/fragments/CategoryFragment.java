package com.drag.wallpaper.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.drag.wallpaper.MainApplication;
import com.drag.wallpaper.adapters.CategoryAdapter;
import com.drag.wallpaper.data_source.DataService;
import com.drag.wallpaper.models.CategoryPOJO;
import com.drag.wallpaper.R;
import java.util.ArrayList;

public class CategoryFragment extends Fragment {

    public CategoryFragment() { }

    private View view;
    private ArrayList<CategoryPOJO> list;
    private CategoryAdapter adapter;
    private DataService dataService;
    private boolean isFragmentReady = false;
    private String pendingQuery = null;
    private boolean isLoadPending = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_reycler, container, false);
        init();
        isFragmentReady = true;
        if (isLoadPending) {
            isLoadPending = false;
            setFragment(pendingQuery);
        } else if (list.isEmpty()) {
            setFragment(null);
        }
        return view;
    }

    private void init() {
        dataService = MainApplication.getDataService(requireActivity().getApplication());
        RecyclerView wallsRecycler = view.findViewById(R.id.recyclerView);
        wallsRecycler.setLayoutManager(new GridLayoutManager(getContext(), 2));
        list = new ArrayList<>();
        adapter = new CategoryAdapter(getContext(), list);
        wallsRecycler.setAdapter(adapter);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setFragment(String query) {
        if (!isFragmentReady) {
            pendingQuery = query;
            isLoadPending = true;
            return;
        }
        list.clear();
        list.addAll(dataService.getCategories(query));
        adapter.notifyDataSetChanged();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void focus() {
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }
}