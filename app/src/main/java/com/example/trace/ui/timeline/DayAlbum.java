package com.example.trace.ui.timeline;

import com.example.trace.data.local.entity.PhotoEntity;

import java.util.List;

public class DayAlbum {

    public final String dayKey;
    public final String dateLabel;
    public final String locationLabel;
    public final int photoCount;
    public final List<PhotoEntity> photos;

    public DayAlbum(String dayKey, String dateLabel, String locationLabel,
                    List<PhotoEntity> photos) {
        this.dayKey = dayKey;
        this.dateLabel = dateLabel;
        this.locationLabel = locationLabel;
        this.photos = photos;
        this.photoCount = photos.size();
    }

    public PhotoEntity coverPhoto() {
        return photos.isEmpty() ? null : photos.get(0);
    }
}
