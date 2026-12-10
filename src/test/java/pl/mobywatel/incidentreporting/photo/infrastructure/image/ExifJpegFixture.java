package pl.mobywatel.incidentreporting.photo.infrastructure.image;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.imageio.ImageIO;

public final class ExifJpegFixture {

    private static final int TIFF_HEADER_SIZE = 8;
    private static final short TYPE_ASCII = 2;
    private static final short TYPE_LONG = 4;
    private static final short TYPE_RATIONAL = 5;
    private static final short TAG_GPS_IFD = (short) 0x8825;
    private static final short TAG_ORIENTATION = 0x0112;
    private static final short TYPE_SHORT = 3;
    private static final int NORMAL_ORIENTATION = 1;

    private ExifJpegFixture() {
    }

    public static byte[] jpegWithGps(double latitude, double longitude, int width, int height) {
        return withExif(plainJpeg(width, height), app1(latitude, longitude, NORMAL_ORIENTATION));
    }

    public static byte[] jpegWithOrientation(int orientation, int width, int height) {
        return withExif(plainJpeg(width, height), app1(0, 0, orientation));
    }

    public static byte[] plainJpeg(int width, int height) {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        graphics.setColor(new Color(60, 120, 60));
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        var output = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "jpeg", output);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return output.toByteArray();
    }

    private static byte[] withExif(byte[] plain, byte[] app1) {
        var output = new ByteArrayOutputStream();
        output.write(plain, 0, 2);
        output.write(app1, 0, app1.length);
        output.write(plain, 2, plain.length - 2);
        return output.toByteArray();
    }

    private static byte[] app1(double latitude, double longitude, int orientation) {
        var tiff = ByteBuffer.allocate(256).order(ByteOrder.BIG_ENDIAN);
        tiff.put((byte) 'M').put((byte) 'M').putShort((short) 42).putInt(TIFF_HEADER_SIZE);
        var ifd0Entries = 2;
        var gpsIfdOffset = TIFF_HEADER_SIZE + 2 + ifd0Entries * 12 + 4;
        tiff.putShort((short) ifd0Entries);
        entry(tiff, TAG_ORIENTATION, TYPE_SHORT, 1, orientation << 16);
        entry(tiff, TAG_GPS_IFD, TYPE_LONG, 1, gpsIfdOffset);
        tiff.putInt(0);
        var gpsEntries = 4;
        var dataOffset = gpsIfdOffset + 2 + gpsEntries * 12 + 4;
        tiff.putShort((short) gpsEntries);
        entry(tiff, (short) 1, TYPE_ASCII, 2, ('N' << 24));
        entry(tiff, (short) 2, TYPE_RATIONAL, 3, dataOffset);
        entry(tiff, (short) 3, TYPE_ASCII, 2, ('E' << 24));
        entry(tiff, (short) 4, TYPE_RATIONAL, 3, dataOffset + 24);
        tiff.putInt(0);
        degrees(tiff, latitude);
        degrees(tiff, longitude);
        var tiffBytes = new byte[tiff.position()];
        tiff.flip().get(tiffBytes);

        var exifHeader = new byte[]{'E', 'x', 'i', 'f', 0, 0};
        var length = 2 + exifHeader.length + tiffBytes.length;
        var segment = ByteBuffer.allocate(2 + length).order(ByteOrder.BIG_ENDIAN);
        segment.put((byte) 0xFF).put((byte) 0xE1).putShort((short) length).put(exifHeader).put(tiffBytes);
        return segment.array();
    }

    private static void entry(ByteBuffer buffer, short tag, short type, int count, int value) {
        buffer.putShort(tag).putShort(type).putInt(count).putInt(value);
    }

    private static void degrees(ByteBuffer buffer, double value) {
        var degrees = (int) value;
        var minutesFull = (value - degrees) * 60;
        var minutes = (int) minutesFull;
        var secondsHundredths = (int) Math.round((minutesFull - minutes) * 60 * 100);
        buffer.putInt(degrees).putInt(1).putInt(minutes).putInt(1).putInt(secondsHundredths).putInt(100);
    }
}