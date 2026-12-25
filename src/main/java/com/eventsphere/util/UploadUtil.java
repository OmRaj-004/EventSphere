package com.eventsphere.util;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Shared multipart file-upload helpers for venue assets.
 */
public final class UploadUtil {

    private static final long MAX_MODEL_BYTES = 25L * 1024L * 1024L;

    private UploadUtil() {
    }

    /**
     * Saves an uploaded .glb 3D model from the "modelFile" multipart field into /models/
     * and returns its relative path (e.g., "models/venue-uuid.glb"), or null if absent/invalid.
     */
    public static String saveGlbModel(HttpServletRequest request, ServletContext context, String prefix)
            throws IOException {
        Part part;
        try {
            part = request.getPart("modelFile");
        } catch (IllegalStateException | ServletException e) {
            return null;
        }
        if (part == null || part.getSize() == 0 || part.getSize() > MAX_MODEL_BYTES) {
            return null;
        }
        String submittedName = part.getSubmittedFileName();
        if (submittedName == null) {
            return null;
        }
        String submitted = Paths.get(submittedName).getFileName().toString();
        if (!submitted.toLowerCase().endsWith(".glb")) {
            return null;
        }
        try (InputStream in = part.getInputStream()) {
            if (!hasGlbMagicHeader(in)) {
                return null;
            }
        }
        String uploadDir = resolveUploadDir(context);
        if (uploadDir == null) {
            return null;
        }
        File dir = new File(uploadDir);
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        String fileName = prefix + "-" + UUID.randomUUID() + ".glb";
        part.write(new File(dir, fileName).getAbsolutePath());
        return "models/" + fileName;
    }

    /**
     * Checks the 4-byte binary glTF ("glTF") magic header at the start of a .glb stream.
     */
    public static boolean hasGlbMagicHeader(InputStream in) throws IOException {
        if (in == null) {
            return false;
        }
        byte[] header = in.readNBytes(4);
        return header.length == 4
                && header[0] == 'g'
                && header[1] == 'l'
                && header[2] == 'T'
                && header[3] == 'F';
    }

    private static String resolveUploadDir(ServletContext context) {
        String realPath = context.getRealPath("/models");
        if (realPath != null && !realPath.isBlank()) {
            return realPath;
        }
        String configured = System.getenv("EVENTSPHERE_UPLOAD_DIR");
        return (configured == null || configured.isBlank()) ? null : configured.trim();
    }

    /**
     * Resolves the final modelUrl from an uploaded file or a validated manual path/URL input.
     */
    public static String resolveModelUrl(HttpServletRequest request, ServletContext context, String prefix)
            throws IOException {
        String uploaded = saveGlbModel(request, context, prefix);
        if (uploaded != null) {
            return uploaded;
        }
        String manual = request.getParameter("modelUrl");
        if (manual == null || manual.isBlank()) {
            return null;
        }
        String trimmed = manual.trim();
        if (trimmed.length() > 255) {
            trimmed = trimmed.substring(0, 255);
        }
        return isValidModelUrl(trimmed) ? trimmed : null;
    }

    /**
     * Allows only safe relative models/*.glb paths or https:// URLs.
     */
    public static boolean isValidModelUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        String lower = url.toLowerCase();
        if (lower.startsWith("https://")) {
            return url.length() > 8 && !url.contains(" ");
        }
        if (url.contains("..") || url.contains("\\") || url.contains(":")) {
            return false;
        }
        return lower.startsWith("models/") && lower.endsWith(".glb") && url.length() > "models/.glb".length();
    }
}
