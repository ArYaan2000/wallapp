package com.drag.wallpaper; // apna package adjust kar

import android.content.Context;
import android.graphics.Bitmap;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import java.util.List;

public class AICategoryTagger {

    public interface OnCategoryDetected {
        void onCategory(String category);
    }

    public static void detectCategory(Context context, String imageUrl, OnCategoryDetected listener) {
        Glide.with(context)
                .asBitmap()
                .load(imageUrl)
                .into(new SimpleTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource,
                                                @Nullable Transition<? super Bitmap> transition) {
                        InputImage image = InputImage.fromBitmap(resource, 0);
                        ImageLabeler labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
                        labeler.process(image)
                                .addOnSuccessListener(labels -> {
                                    String bestCategory = mapLabelsToCategory(labels);
                                    listener.onCategory(bestCategory);
                                })
                                .addOnFailureListener(e -> listener.onCategory("Others"));
                    }
                });
    }

    private static String mapLabelsToCategory(List<ImageLabel> labels) {
        for (ImageLabel label : labels) {
            String text = label.getText().toLowerCase();
            if (text.contains("tree") || text.contains("plant") || text.contains("flower")) return "Nature";
            if (text.contains("car") || text.contains("vehicle") || text.contains("motorcycle")) return "Vehicles";
            if (text.contains("building") || text.contains("architecture")) return "Architecture";
            if (text.contains("food") || text.contains("dish")) return "Food";
            if (text.contains("animal") || text.contains("cat") || text.contains("dog")) return "Animal";
            if (text.contains("sky") || text.contains("space") || text.contains("moon")) return "Space";
            // aur rules daal sakte ho
        }
        return "Abstract"; // default
    }
}