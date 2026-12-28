package studio;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

final class ReviewMedia {
    private static final String TIME = "((?:[0-9]{2}:)?[0-5][0-9]:[0-5][0-9]\\.[0-9]{3})";
    private static final Pattern CUE = Pattern.compile(TIME + "[ \\t]+-->[ \\t]+" + TIME);

    record Upload(String filename, int durationMs) {}

    static Upload save(Path directory, MultipartFile file, boolean caption) {
        String suffix = caption ? ".vtt" : ".mp4";
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(suffix)
                || file.isEmpty() || file.getSize() > (caption ? 1 : 100) * 1024 * 1024) {
            throw new IllegalArgumentException(caption ? "请上传 1 MB 以内的 WebVTT 字幕" : "请上传 100 MB 以内的 MP4 视频");
        }
        try {
            Files.createDirectories(directory);
            Path path = Files.createTempFile(directory, "cut-", suffix);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            throw new IllegalStateException("清理未保存的剪辑文件失败", e);
                        }
                    }
                }
            });
            file.transferTo(path);
            if (caption && !validCaption(path)) {
                throw new IllegalArgumentException("请使用 UTF-8 纯文本 WebVTT 字幕，检查时间码并移除样式和标签");
            }
            int duration = caption ? 0 : durationMs(path);
            if (!caption && duration <= 0) {
                throw new IllegalArgumentException("无法识别 MP4 文件，请重新导出视频");
            }
            return new Upload(path.getFileName().toString(), duration);
        } catch (java.nio.charset.MalformedInputException e) {
            throw new IllegalArgumentException("请将字幕保存为 UTF-8 编码");
        } catch (IOException e) {
            throw new IllegalStateException("媒体文件保存失败，请稍后重试", e);
        }
    }

    // 只接收纯文本提示块，拒绝样式、外部资源和内嵌标记。
    private static boolean validCaption(Path path) throws IOException {
        String text = Files.readString(path).replace("\r\n", "\n").replace('\r', '\n');
        if (text.startsWith("\uFEFF")) text = text.substring(1);
        if (text.contains("<") || text.contains("\0")) return false;
        String[] blocks = text.stripTrailing().split("\n{2,}");
        if (blocks.length < 2 || !blocks[0].stripTrailing().equals("WEBVTT")) return false;
        for (int i = 1; i < blocks.length; i++) {
            String[] lines = blocks[i].split("\n", 3);
            int timing = lines[0].contains("-->") ? 0 : 1;
            if (lines.length <= timing + 1 || lines[timing + 1].isBlank()) return false;
            if (timing == 1 && !lines[0].matches("[0-9]+")) return false;
            var cue = CUE.matcher(lines[timing].strip());
            if (!cue.matches() || fullTime(cue.group(1)).compareTo(fullTime(cue.group(2))) >= 0) return false;
        }
        return true;
    }

    private static String fullTime(String time) {
        return time.length() == 9 ? "00:" + time : time;
    }

    // 检查 MP4 顶层盒子的类型和边界，具体编码由浏览器解码。
    private static int durationMs(Path path) throws IOException {
        try (var input = new RandomAccessFile(path.toFile(), "r")) {
            long length = input.length();
            int duration = 0;
            boolean data = false;
            byte[] code = new byte[4];
            int boxes = 0;
            for (long offset = 0; offset < length; ) {
                long remaining = length - offset;
                // 限制畸形文件触发的随机读取次数。
                if (remaining < 8 || ++boxes > 65536) return 0;
                input.seek(offset);
                long size = Integer.toUnsignedLong(input.readInt());
                input.readFully(code);
                String type = new String(code, StandardCharsets.US_ASCII);
                if (size == 1) {
                    if (remaining < 16) return 0;
                    size = input.readLong();
                } else if (size == 0) {
                    size = remaining;
                }
                long header = input.getFilePointer() - offset;
                if (size < header || size > remaining) return 0;
                if (offset == 0) {
                    if (!type.equals("ftyp") || size < header + 8) return 0;
                    input.readFully(code);
                    if (!new String(code, StandardCharsets.US_ASCII).matches("isom|iso[2-9]|mp4[12]|avc1|M4V |dash|MSNV")) return 0;
                }
                if (type.equals("moov") && size >= header + 8) duration = movieTime(input,offset+size);
                if (type.equals("mdat") && size > header) data = true;
                offset += size;
            }
            return data ? duration : 0;
        }
    }

    // 从标准 MP4 的 mvhd 读取时间基与片长。无法确定片长的分片流不用于审片。
    private static int movieTime(RandomAccessFile input, long end) throws IOException {
        for (int i=0; i<4096 && input.getFilePointer()+8<=end; i++) {
            long start = input.getFilePointer();
            long size = Integer.toUnsignedLong(input.readInt());
            int type = input.readInt();
            if (size < 8 || size > end-start) break;
            if (type == 0x6d766864) { // mvhd
                if (size < 28) return 0;
                int version = input.readUnsignedByte();
                if (version > 1 || (version == 1 && size < 40)) return 0;
                input.seek(start + (version == 1 ? 28 : 20));
                long scale = Integer.toUnsignedLong(input.readInt());
                long units = version == 1 ? input.readLong() : Integer.toUnsignedLong(input.readInt());
                if (scale == 0 || units <= 0) return 0;
                double ms = units * 1000.0 / scale;
                return ms > Integer.MAX_VALUE ? 0 : (int)Math.ceil(ms);
            }
            input.seek(start+size);
        }
        return 0;
    }
}
