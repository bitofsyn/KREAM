package com.project.kream.Util;

import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;

/**
 * 업로드된 이미지를 정적 리소스 폴더에 저장한다.
 * 파일 이름에 섞인 경로("../" 등)는 버리고, 이미지 확장자만 받는다.
 */
public final class ImageStorage {
    public static final String PRODUCT_DIR = "product";
    public static final String STYLE_DIR = "styleImg";

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final Path ROOT = Paths.get(System.getProperty("user.dir"), "src", "main", "resources", "static", "lib");

    private ImageStorage() {
    }

    /** 저장한 파일. name 은 경로가 제거된 파일 이름, path 는 저장된 전체 경로 */
    public static final class Stored {
        public final String name;
        public final String path;
        public final long size;

        Stored(String name, String path, long size) {
            this.name = name;
            this.path = path;
            this.size = size;
        }
    }

    public static Stored store(String directory, MultipartFile file) throws IOException {
        return store(ROOT.resolve(directory), file);
    }

    static Stored store(Path directory, MultipartFile file) throws IOException {
        String name = safeName(file.getOriginalFilename());
        Path base = directory.toAbsolutePath().normalize();
        Path target = base.resolve(name).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("허용되지 않는 파일 이름입니다.");
        }
        Files.createDirectories(base);
        file.transferTo(target.toFile());
        return new Stored(name, target.toString(), file.getSize());
    }

    /** 경로 구분자 앞부분을 떼어 낸 파일 이름을 돌려준다. 이미지 확장자가 아니면 거부한다. */
    static String safeName(String originalFilename) {
        if (originalFilename == null) {
            throw new IllegalArgumentException("파일 이름이 없습니다.");
        }
        String name = originalFilename.substring(Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\')) + 1).trim();
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || name.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("허용되지 않는 파일 이름입니다.");
        }
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("이미지 파일만 올릴 수 있습니다.");
        }
        return name;
    }

    public static void delete(String path) {
        File file = new File(path);
        if (file.exists()) {
            file.delete();
        }
    }
}
