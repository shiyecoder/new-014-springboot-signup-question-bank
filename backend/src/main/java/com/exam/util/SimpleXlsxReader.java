package com.exam.util;

import com.exam.common.BizException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 极简 xlsx 读取器：xlsx 本质是 zip + XML，成绩导入只需要「读第一个工作表的值」，
 * 因此不引入 Apache POI（省掉 20MB 依赖），直接解 sharedStrings.xml 与 sheet1.xml。
 * 支持共享字符串（t="s"）与内联字符串（t="inlineStr"），空单元格按列号补位。
 */
public final class SimpleXlsxReader {

    private static final Pattern ROW = Pattern.compile("<row[^>]*>(.*?)</row>", Pattern.DOTALL);
    private static final Pattern CELL = Pattern.compile("<c([^>]*)>(.*?)</c>", Pattern.DOTALL);
    private static final Pattern ATTR_R = Pattern.compile("r=\"([A-Z]+)(\\d+)\"");
    private static final Pattern TYPE = Pattern.compile("t=\"([a-zA-Z]+)\"");
    private static final Pattern V = Pattern.compile("<v>(.*?)</v>", Pattern.DOTALL);
    private static final Pattern T = Pattern.compile("<t[^>]*>(.*?)</t>", Pattern.DOTALL);

    private SimpleXlsxReader() {
    }

    public static List<List<String>> read(byte[] bytes) {
        Map<String, String> shared = new HashMap<>();
        StringBuilder sheet = new StringBuilder();
        try (InputStream in = new ByteArrayInputStream(bytes); ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.equals("xl/sharedStrings.xml")) {
                    String xml = new String(zip.readAllBytes(), "UTF-8");
                    Matcher si = Pattern.compile("<si>(.*?)</si>", Pattern.DOTALL).matcher(xml);
                    int idx = 0;
                    while (si.find()) {
                        StringBuilder text = new StringBuilder();
                        Matcher t = T.matcher(si.group(1));
                        while (t.find()) {
                            text.append(t.group(1));
                        }
                        shared.put(String.valueOf(idx++), unescape(text.toString()));
                    }
                } else if (name.startsWith("xl/worksheets/sheet1.xml")) {
                    sheet.append(new String(zip.readAllBytes(), "UTF-8"));
                }
            }
        } catch (Exception e) {
            throw new BizException("Excel 解析失败：" + e.getMessage());
        }
        if (sheet.length() == 0) {
            throw new BizException("未找到工作表内容，请确认文件为 .xlsx 格式");
        }
        List<List<String>> rows = new ArrayList<>();
        Matcher rm = ROW.matcher(sheet);
        while (rm.find()) {
            List<String> row = new ArrayList<>();
            Matcher cm = CELL.matcher(rm.group(1));
            while (cm.find()) {
                String attrs = cm.group(1);
                String inner = cm.group(2);
                String type = attr(TYPE, attrs);
                String col = "A";
                Matcher ar = ATTR_R.matcher(attrs);
                if (ar.find()) {
                    col = ar.group(1);
                }
                int colIndex = columnIndex(col);
                while (row.size() < colIndex) {
                    row.add("");
                }
                String value = "";
                if ("s".equals(type)) {
                    Matcher v = V.matcher(inner);
                    if (v.find()) {
                        value = shared.getOrDefault(v.group(1), "");
                    }
                } else if ("inlineStr".equals(type)) {
                    Matcher t = T.matcher(inner);
                    StringBuilder sb = new StringBuilder();
                    while (t.find()) {
                        sb.append(t.group(1));
                    }
                    value = unescape(sb.toString());
                } else {
                    Matcher v = V.matcher(inner);
                    if (v.find()) {
                        value = v.group(1);
                    }
                }
                row.add(value.trim());
            }
            if (!row.isEmpty()) {
                rows.add(row);
            }
        }
        return rows;
    }

    private static String attr(Pattern p, String attrs) {
        Matcher m = p.matcher(attrs);
        return m.find() ? m.group(1) : "";
    }

    /** A→1, B→2, AA→27 */
    private static int columnIndex(String letters) {
        int n = 0;
        for (char c : letters.toCharArray()) {
            n = n * 26 + (c - 'A' + 1);
        }
        return n;
    }

    private static String unescape(String s) {
        return s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&apos;", "'").replace("&amp;", "&");
    }
}
