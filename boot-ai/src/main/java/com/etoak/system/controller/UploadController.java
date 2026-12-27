package com.etoak.system.controller;

import com.etoak.system.vo.ResultVO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import java.nio.file.*;
import java.io.*;
import java.util.UUID;
import javax.imageio.ImageIO;

@RestController
@RequestMapping("/api")
public class UploadController {
    private final Path root=Path.of("uploads").toAbsolutePath();

    @PostMapping("/upload/file")
    public ResultVO<String> upload(@RequestParam MultipartFile file) throws IOException {
        if(file.isEmpty()) throw new IllegalArgumentException("图片为空");
        try(var in=ImageIO.createImageInputStream(file.getInputStream())){
            var readers=ImageIO.getImageReaders(in);
            if(!readers.hasNext()) throw new IllegalArgumentException("请选择 PNG 或 JPEG 图片");
            var reader=readers.next();
            try {
                reader.setInput(in);
                String fmt=reader.getFormatName().toLowerCase();
                if(!fmt.matches("jpeg|png") || (long)reader.getWidth(0)*reader.getHeight(0)>16000000)
                    throw new IllegalArgumentException("仅支持1600万像素以内的 PNG、JPEG 图片");
                String name=UUID.randomUUID()+(fmt.equals("png")?".png":".jpg");
                Files.createDirectories(root);
                ImageIO.write(reader.read(0),fmt,root.resolve(name).toFile());
                return ResultVO.success("/api/images/"+name);
            } finally {reader.dispose();}
        }
    }

    @GetMapping("/images/{name}")
    public ResponseEntity<byte[]> image(@PathVariable String name) throws IOException {
        Path file=root.resolve(name);
        if(!name.matches("[0-9a-f-]{36}[.](png|jpg)") || !Files.isRegularFile(file))
            return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(name.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                .body(Files.readAllBytes(file));
    }
}
