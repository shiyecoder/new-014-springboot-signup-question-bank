package com.exam.controller;

import com.exam.common.BizException;
import com.exam.common.LoginUser;
import com.exam.common.Result;
import com.exam.entity.SysFile;
import com.exam.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传：统一落盘到 uploads/{bizType}/yyyyMM/，写 sys_file 后返回 fileId 与可访问 url。
 * 只允许图片与 PDF，校验扩展名与大小（需求文档非功能需求：上传校验扩展名与 MIME）。
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private static final List<String> ALLOWED = List.of("jpg", "jpeg", "png", "webp", "pdf");

    @Resource
    private SysFileMapper fileMapper;

    @Value("${app.upload-path}")
    private String uploadPath;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(defaultValue = "common") String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".") ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED.contains(ext)) {
            throw new BizException("仅支持 jpg / png / webp / pdf 格式");
        }
        if (file.getSize() > 20L * 1024 * 1024) {
            throw new BizException("单个文件不能超过 20MB");
        }
        String month = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String relative = "/uploads/" + bizType + "/" + month + "/" + UUID.randomUUID().toString().replace("-", "")
                + "." + ext;
        File dir = new File(uploadPath, bizType + "/" + month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("上传目录创建失败");
        }
        try {
            file.transferTo(new File(uploadPath, relative.replace("/uploads/", "")));
        } catch (Exception e) {
            throw new BizException("文件保存失败：" + e.getMessage());
        }
        SysFile record = new SysFile();
        record.setBizType(bizType);
        record.setOriginName(origin);
        record.setStoragePath(relative);
        record.setFileSize(file.getSize());
        record.setMimeType(file.getContentType());
        record.setUploaderId(LoginUser.id());
        record.setCreateTime(LocalDateTime.now());
        fileMapper.insert(record);

        Map<String, Object> data = new HashMap<>();
        data.put("fileId", record.getId());
        data.put("url", relative);
        data.put("name", origin);
        return Result.ok(data);
    }
}
