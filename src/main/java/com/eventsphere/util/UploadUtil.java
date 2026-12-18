package com.eventsphere.util;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import java.io.File;
import java.io.IOException;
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
        String uploadDir = context.getRealPath("/models");
        if (uploadDir == null) {
            return null;
        }
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String fileName = prefix + "-" + UUID.randomUUID() + ".glb";
        part.write(new File(dir, fileName).getAbsolutePath());
        return "models/" + fileName;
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
