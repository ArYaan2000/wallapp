package com.drag.wallpaper.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.drag.wallpaper.R;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        setupSocialLinks();
        setupApps();
    }

    private void setupSocialLinks() {

        findViewById(R.id.btnInstagram).setOnClickListener(v ->
                openUrl("https://instagram.com/asli_iqbal"));

        findViewById(R.id.btnYoutube).setOnClickListener(v ->
                openUrl("https://youtube.com/@your_channel"));

        findViewById(R.id.btnFacebook).setOnClickListener(v ->
                openUrl("https://facebook.com/your_page"));
    }

    private void setupApps() {

        findViewById(R.id.btnApp1).setOnClickListener(v ->
                openUrl("https://play.google.com/store/apps/details?id=app1"));


    }

    private void openUrl(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }
}