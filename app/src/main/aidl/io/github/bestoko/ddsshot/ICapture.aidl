package io.github.bestoko.ddsshot;
import android.os.ParcelFileDescriptor;
interface ICapture {
    void destroy() = 16777114;
    ParcelFileDescriptor capture(int width) = 1;
    ParcelFileDescriptor pixels(int width, boolean raw) = 2;
}
