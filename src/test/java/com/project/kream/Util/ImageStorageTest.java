package com.project.kream.Util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageStorageTest {

    @Test
    void 파일_이름에_섞인_경로는_버리고_이름만_쓴다() {
        assertThat(ImageStorage.safeName("../../../etc/cron.d/shoes.png")).isEqualTo("shoes.png");
        assertThat(ImageStorage.safeName("C:\\fakepath\\shoes.JPG")).isEqualTo("shoes.JPG");
        assertThat(ImageStorage.safeName("조던 1.jpeg")).isEqualTo("조던 1.jpeg");
    }

    @ParameterizedTest
    @ValueSource(strings = {"shell.jsp", "page.html", "script.js", "image.svg", "noextension", ".png", "photo.png.exe", ".."})
    void 이미지_확장자가_아니면_거부한다(String filename) {
        assertThatThrownBy(() -> ImageStorage.safeName(filename)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 파일_이름이_없으면_거부한다() {
        assertThatThrownBy(() -> ImageStorage.safeName(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 지정한_폴더_안에만_저장한다(@TempDir Path directory) throws Exception {
        Path uploads = directory.resolve("uploads");
        MockMultipartFile file = new MockMultipartFile("files", "../escape.png", "image/png", new byte[]{1, 2, 3});

        ImageStorage.Stored stored = ImageStorage.store(uploads, file);

        assertThat(stored.name).isEqualTo("escape.png");
        assertThat(stored.size).isEqualTo(3);
        assertThat(Path.of(stored.path)).isEqualTo(uploads.resolve("escape.png")).exists();
        assertThat(Files.exists(directory.resolve("escape.png"))).isFalse();
    }

    @Test
    void 저장한_파일을_지울_수_있다(@TempDir Path directory) throws Exception {
        ImageStorage.Stored stored = ImageStorage.store(directory,
                new MockMultipartFile("files", "a.gif", "image/gif", new byte[]{1}));

        ImageStorage.delete(stored.path);

        assertThat(Path.of(stored.path)).doesNotExist();
    }
}
