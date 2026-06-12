package com.drag.wallpaper.fragments;

import android.annotation.SuppressLint;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdLoader;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.nativead.NativeAd;
import com.google.android.gms.ads.nativead.NativeAdOptions;
import com.drag.wallpaper.MainApplication;
import com.drag.wallpaper.R;
import com.drag.wallpaper.data_source.DataService;
import com.drag.wallpaper.adapters.WallsAdapter;
import com.drag.wallpaper.models.WallsPOJO;
import java.util.ArrayList;

public class WallsFragment extends Fragment {

    private static final String TAG = "WallsFragment";

    public WallsFragment() { }

    private View view;
    private ArrayList<WallsPOJO> list;
    private ArrayList<Integer> adPositionList;
    private ArrayList<NativeAd> nativeAdList;
    private WallsAdapter adapter;
    private DataService dataService;
    private boolean isScrollLoad = false;
    private int lastFetch = 0;
    private boolean atEnd = false;
    private LinearLayout errorLayout;
    private ProgressBar progressBar;

    private DataService.QueryType type = DataService.QueryType.NONE;
    private String extras;
    private boolean isFragmentReady = false;
    private boolean pendingLoad = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_reycler, container, false);
        init();
        isFragmentReady = true;
        if (pendingLoad) {
            pendingLoad = false;
            setFragment(type, extras);
        } else if (type == DataService.QueryType.NONE && (list == null || list.isEmpty())) {
            fetchWalls(1);
        }
        return view;
    }

    private void init() {
        Log.d("tagtag", "init");
        dataService = MainApplication.getDataService(requireActivity().getApplication());

        list = new ArrayList<>();
        adPositionList = new ArrayList<>();
        nativeAdList = new ArrayList<>();

        errorLayout = view.findViewById(R.id.errorLayout);
        progressBar = view.findViewById(R.id.progressBar);
        RecyclerView wallsRecycler = view.findViewById(R.id.recyclerView);
        final StaggeredGridLayoutManager manager =
                new StaggeredGridLayoutManager(2, LinearLayoutManager.VERTICAL);
        wallsRecycler.setLayoutManager(manager);

        adapter = new WallsAdapter(getContext(), dataService, list, DataService.QueryType.NONE);
        adapter.setOnRemoveFromFavSection(this::handleErrorLayout);
        wallsRecycler.setAdapter(adapter);

        wallsRecycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (list.isEmpty()) return;
                int currentItems = manager.getChildCount();
                int totalItems = manager.getItemCount();
                int[] firstVisibleItemPositions = new int[list.size()];
                int scrollOutItems = 0;
                if (list.size() >= 2) {
                    scrollOutItems = manager.findFirstVisibleItemPositions(firstVisibleItemPositions)[0];
                }
                if (isScrollLoad && (currentItems + scrollOutItems >= totalItems)) {
                    isScrollLoad = false;
                    if (!atEnd) {
                        fetchWalls(lastFetch + 1);
                        Log.d(TAG, "scroll to bottom " + type);
                    }
                }
            }
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setFragment(DataService.QueryType type, String extras) {
        Log.d(TAG, "setFragment " + type);
        this.type = type;
        this.extras = extras;

        if (!isFragmentReady) {
            pendingLoad = true;
            return;
        }

        isScrollLoad = false;
        lastFetch = 0;
        atEnd = false;

        list.clear();
        adapter.setType(type);
        adapter.notifyDataSetChanged();

        progressBar.setVisibility(View.VISIBLE);
        errorLayout.setVisibility(View.GONE);
        setErrorLayout();
        fetchWalls(1);
        if (!atEnd && nativeAdList.isEmpty()) loadNativeAds();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void focus() {
        if (list == null) return;
        Log.d("tagtag", "focus, " + list.size() + " " + type);
        if (type == DataService.QueryType.FAVORITE) {
            adPositionList.clear();
            list.clear();
            adapter.notifyDataSetChanged();
            fetchWalls(1);
        } else {
            adapter.notifyDataSetChanged();
        }
    }

    private void setErrorLayout() {
        ImageView errorImage = errorLayout.findViewById(R.id.errorImage);
        TextView errorTitle = errorLayout.findViewById(R.id.errorTitle);
        if (type == DataService.QueryType.FAVORITE) {
            errorImage.setImageResource(R.drawable.no_fav);
            errorTitle.setText(R.string.no_fav);
        } else {
            errorImage.setImageResource(R.drawable.no_res);
            errorTitle.setText(R.string.no_res);
        }
    }

    private void handleErrorLayout() {
        if (list != null && list.isEmpty()) {
            errorLayout.setVisibility(View.VISIBLE);
        } else {
            errorLayout.setVisibility(View.GONE);
        }
    }

    private void fetchWalls(int page) {
        Log.d(TAG, "fetch page: " + page + " type: " + type);
        if (page == 1) {
            errorLayout.setVisibility(View.GONE);
            progressBar.setVisibility(View.VISIBLE);
        }
        dataService.getWallpapers(page, type, extras, wallpapers -> handleRes(page, wallpapers));
    }

    private void handleRes(int page, ArrayList<WallsPOJO> walls) {
        if (getActivity() == null || !isAdded()) return;

        if (walls.isEmpty()) {
            atEnd = true;
            progressBar.setVisibility(View.GONE);
            handleErrorLayout();
            removeLoadingPlaceholders();
            return;
        }

        if (page == 1) {
            list.clear();
            adapter.notifyDataSetChanged();
        } else {
            removeLoadingPlaceholders();
        }

        int startPos = list.size();
        
        // Items add karo
        if (walls.size() > 2) {
            list.addAll(walls.subList(0, 2));
            // Ad logic
            if (page > 1 && !atEnd) {
                adPositionList.add(list.size());
                if (nativeAdList.isEmpty()) {
                    list.add(new WallsPOJO((NativeAd) null));
                } else {
                    int adPos = (adPositionList.size() - 1) % nativeAdList.size();
                    list.add(new WallsPOJO(nativeAdList.get(adPos)));
                }
            }
            list.addAll(walls.subList(2, walls.size()));
        } else {
            list.addAll(walls);
        }

        // Agar aur pages hain toh loading placeholders add karo
        if (!atEnd && walls.size() >= DataService.PER_PAGE_ITEM) {
            list.add(new WallsPOJO(false));
            list.add(new WallsPOJO(false));
        }

        adapter.notifyItemRangeInserted(startPos, list.size() - startPos);

        lastFetch = page;
        isScrollLoad = true;
        progressBar.setVisibility(View.GONE);
        handleErrorLayout();
    }

    private void removeLoadingPlaceholders() {
        if (list.isEmpty()) return;
        int size = list.size();
        boolean removed = false;
        for (int i = size - 1; i >= 0 && i >= size - 2; i--) {
            if (list.get(i).getViewType() == -1) {
                list.remove(i);
                adapter.notifyItemRemoved(i);
                removed = true;
            }
        }
    }

    private void loadNativeAds() {
        AdLoader adLoader = new AdLoader.Builder(requireContext(), getString(R.string.native_ad_id))
                .forNativeAd(nativeAd -> {
                    if (isDetached() || getActivity() == null) {
                        nativeAd.destroy();
                        return;
                    }
                    nativeAdList.add(nativeAd);
                    if (!adPositionList.isEmpty()) {
                        for (int i = 0; i < adPositionList.size(); i++) {
                            int pos = adPositionList.get(i);
                            int adPos = i % nativeAdList.size();
                            list.set(pos, new WallsPOJO(nativeAdList.get(adPos)));
                            adapter.notifyItemChanged(pos);
                        }
                    }
                })
                .withAdListener(new AdListener() {
                    @Override public void onAdFailedToLoad(@NonNull LoadAdError adError) { }
                })
                .withNativeAdOptions(new NativeAdOptions.Builder().build())
                .build();
        adLoader.loadAds(new AdRequest.Builder().build(), 2);
    }
}