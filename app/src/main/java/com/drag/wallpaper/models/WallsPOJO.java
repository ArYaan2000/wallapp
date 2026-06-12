package com.drag.wallpaper.models;

import com.google.android.gms.ads.nativead.NativeAd;

import java.io.Serializable;

public class WallsPOJO implements Serializable {
    private final int viewType;
    private final String name, previewUrl, url, categories;
    private final boolean premium, isLive;
    private NativeAd nativeAd;

    public WallsPOJO(String url, String name, String previewUrl, String categories, boolean premium) {
        this(url, name, previewUrl, categories, premium, false);
    }

    public WallsPOJO(String url, String name, String previewUrl, String categories, boolean premium, boolean isLive) {
        this.viewType = 0;
        this.name = name;
        this.previewUrl = previewUrl;
        this.url = url;
        this.categories = categories;
        this.premium = premium;
        this.isLive = isLive;
        nativeAd = null;
    }

    public WallsPOJO(NativeAd nativeAd){
        viewType = -2;
        this.name = null;
        this.previewUrl = null;
        this.url = null;
        this.categories = null;
        this.premium = false;
        this.isLive = false;
        this.nativeAd = nativeAd;
    }
    public WallsPOJO(boolean fullSize){
        viewType = fullSize ? -3 : -1;
        this.name = null;
        this.previewUrl = null;
        this.url = null;
        this.categories = null;
        this.premium = false;
        this.isLive = false;
        this.nativeAd = null;
    }

    public NativeAd getNativeAd() {
        return nativeAd;
    }

    public int getViewType() {
        return viewType;
    }

    public String getPreviewUrl() {
        return previewUrl;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public boolean isPremium() {
        return premium;
    }

    public boolean isLive() {
        return isLive;
    }

    public String getCategories() {
        return categories;
    }

    public void setNativeAd(NativeAd nativeAd) {
        this.nativeAd = nativeAd;
    }
}
