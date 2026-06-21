package com.example.trace.data.local;

import android.content.Context;

import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.data.model.BackupPayload;
import com.google.gson.Gson;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PhotoFileStore {

    private static volatile PhotoFileStore instance;

    private final File dataFile;
    private final Gson gson = new Gson();
    private final Object lock = new Object();
    private long nextId = 1;

    private PhotoFileStore(Context context) {
        dataFile = new File(context.getApplicationContext().getFilesDir(), "photos.json");
        loadNextId();
    }

    public static PhotoFileStore getInstance(Context context) {
        if (instance == null) {
            synchronized (PhotoFileStore.class) {
                if (instance == null) {
                    instance = new PhotoFileStore(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public List<PhotoEntity> getAll() {
        synchronized (lock) {
            List<PhotoEntity> photos = new ArrayList<>(readPayload().photos);
            Collections.sort(photos, new Comparator<PhotoEntity>() {
                @Override
                public int compare(PhotoEntity a, PhotoEntity b) {
                    return Long.compare(b.takenAt, a.takenAt);
                }
            });
            return photos;
        }
    }

    public List<PhotoEntity> getSince(long fromTime) {
        List<PhotoEntity> result = new ArrayList<>();
        for (PhotoEntity photo : getAll()) {
            if (photo.takenAt >= fromTime) {
                result.add(photo);
            }
        }
        return result;
    }

    public List<PhotoEntity> getGeoSince(long fromTime) {
        List<PhotoEntity> result = new ArrayList<>();
        for (PhotoEntity photo : getSince(fromTime)) {
            if (photo.latitude != null && photo.longitude != null) {
                result.add(photo);
            }
        }
        return result;
    }

    public List<Long> getAllMediaIds() {
        List<Long> ids = new ArrayList<>();
        for (PhotoEntity photo : getAll()) {
            ids.add(photo.mediaId);
        }
        return ids;
    }

    public int count() {
        return getAll().size();
    }

    public int countGeo() {
        int count = 0;
        for (PhotoEntity photo : getAll()) {
            if (photo.latitude != null) {
                count++;
            }
        }
        return count;
    }

    public long insert(PhotoEntity entity) {
        synchronized (lock) {
            BackupPayload payload = readPayload();
            for (PhotoEntity existing : payload.photos) {
                if (existing.mediaId == entity.mediaId) {
                    return -1;
                }
            }
            if (entity.id <= 0) {
                entity.id = nextId++;
            }
            payload.photos.add(entity);
            writePayload(payload);
            return entity.id;
        }
    }

    public void insertAll(List<PhotoEntity> entities) {
        synchronized (lock) {
            BackupPayload payload = readPayload();
            Set<Long> mediaIds = new HashSet<>();
            for (PhotoEntity photo : payload.photos) {
                mediaIds.add(photo.mediaId);
            }
            for (PhotoEntity entity : entities) {
                if (mediaIds.contains(entity.mediaId)) {
                    continue;
                }
                if (entity.id <= 0) {
                    entity.id = nextId++;
                } else if (entity.id >= nextId) {
                    nextId = entity.id + 1;
                }
                payload.photos.add(entity);
                mediaIds.add(entity.mediaId);
            }
            writePayload(payload);
        }
    }

    public void update(PhotoEntity entity) {
        synchronized (lock) {
            BackupPayload payload = readPayload();
            for (int i = 0; i < payload.photos.size(); i++) {
                if (payload.photos.get(i).id == entity.id) {
                    payload.photos.set(i, entity);
                    writePayload(payload);
                    return;
                }
            }
        }
    }

    public void deleteById(long id) {
        synchronized (lock) {
            BackupPayload payload = readPayload();
            for (int i = 0; i < payload.photos.size(); i++) {
                if (payload.photos.get(i).id == id) {
                    payload.photos.remove(i);
                    writePayload(payload);
                    return;
                }
            }
        }
    }

    public void deleteAll() {
        synchronized (lock) {
            writePayload(new BackupPayload());
            nextId = 1;
        }
    }

    public void replaceAll(List<PhotoEntity> entities) {
        synchronized (lock) {
            BackupPayload payload = new BackupPayload();
            nextId = 1;
            if (entities != null) {
                for (PhotoEntity entity : entities) {
                    if (entity.id <= 0) {
                        entity.id = nextId++;
                    } else if (entity.id >= nextId) {
                        nextId = entity.id + 1;
                    }
                    payload.photos.add(entity);
                }
            }
            writePayload(payload);
        }
    }

    private void loadNextId() {
        synchronized (lock) {
            for (PhotoEntity photo : readPayload().photos) {
                if (photo.id >= nextId) {
                    nextId = photo.id + 1;
                }
            }
        }
    }

    private BackupPayload readPayload() {
        if (!dataFile.exists()) {
            return new BackupPayload();
        }
        try (FileReader reader = new FileReader(dataFile)) {
            BackupPayload payload = gson.fromJson(reader, BackupPayload.class);
            if (payload == null || payload.photos == null) {
                return new BackupPayload();
            }
            return payload;
        } catch (IOException e) {
            return new BackupPayload();
        }
    }

    private void writePayload(BackupPayload payload) {
        try (FileWriter writer = new FileWriter(dataFile)) {
            gson.toJson(payload, writer);
        } catch (IOException e) {
            throw new IllegalStateException("写入本地照片数据失败", e);
        }
    }
}
