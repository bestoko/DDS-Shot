package io.github.bestoko.ddsshot;
import android.view.Surface;
import android.graphics.Bitmap;
import android.os.ParcelFileDescriptor;
interface IMirror {
    void destroy() = 16777114;
    int uid() = 1;
    void mirror(int width, in Surface surface) = 2;
    ParcelFileDescriptor keys() = 3;
    void clear() = 4;
    void stopKeys() = 5;
    ParcelFileDescriptor audio() = 6;
    ParcelFileDescriptor pixels(int width, boolean raw) = 7;
    Bitmap snapshot(int width) = 8;
    void focusMode(boolean enabled) = 9;
    String foreground() = 10;
}
