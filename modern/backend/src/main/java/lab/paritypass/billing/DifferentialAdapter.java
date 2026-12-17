package lab.paritypass.billing;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemLoopException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DifferentialAdapter {
    private static final HexFormat HEX = HexFormat.of();

    record Request(int schema_version, Batch program, String witness_id, LoweredInputs lowered_inputs) {}
    record LoweredInputs(int schema_version, Map<String, Fixture> files, Map<String, String> environment) {}
    record Fixture(String kind, String data_hex, String link_target, List<String> indexed_records_hex,
                   Integer indexed_record_width) {}
    record WrittenFile(String path, String data_hex, List<String> records_hex) {}
    record Response(int schema_version, int return_code, List<WrittenFile> files, String stdout_hex,
                    String stderr_hex, String screen_buffer_hex, String commarea_hex,
                    List<Object> db_writes, List<Object> vsam_writes) {}

    static void run(InputStream in, OutputStream out) throws IOException {
        ObjectMapper json = new ObjectMapper();
        Request request = json.readValue(in, Request.class);
        json.writeValue(out, execute(request));
    }

    static Response execute(Request request) {
        LoweredInputs lowered = request.lowered_inputs();
        if (request.schema_version() != 1 || lowered.schema_version() != 1) {
            throw new IllegalArgumentException("Expected v1 request and lowered inputs");
        }

        Batch batch = request.program();
        String input = Batch.binding(lowered.environment(), batch.inputDd);
        String output = Batch.binding(lowered.environment(), batch.outputDd);
        Fixtures fixtures = new Fixtures(lowered.files());
        Batch.Result result = batch.run(() -> fixtures.read(Path.of(input)), () -> fixtures.write(Path.of(output)));
        List<WrittenFile> files = new ArrayList<>();
        if (fixtures.written != null) {
            byte[] data = fixtures.written.toByteArray();
            if (data.length > 0 || !Arrays.equals(data, fixtures.previousOutput)) {
                List<String> records = new ArrayList<>();
                for (int start = 0; start < data.length; start += batch.outputWidth) {
                    records.add(HEX.formatHex(data, start, Math.min(data.length, start + batch.outputWidth)));
                }
                files.add(new WrittenFile(output, HEX.formatHex(data), records));
            }
        }
        return new Response(1, result.returnCode(), files, "",
                HEX.formatHex(result.stderr().getBytes(StandardCharsets.UTF_8)), null, null, List.of(), List.of());
    }

    private static final class Fixtures {
        private final Map<Path, Fixture> files = new LinkedHashMap<>();
        private ByteArrayOutputStream written;
        private byte[] previousOutput;
        private Path writtenPath;

        Fixtures(Map<String, Fixture> inputs) {
            inputs.forEach((name, value) -> files.put(Path.of(name).normalize(), value));
        }

        InputStream read(Path name) throws IOException {
            Path path = resolve(name);
            Fixture file = files.get(path);
            if (file == null) {
                throw new NoSuchFileException(name.toString());
            }
            if (file.kind().equals("directory")) {
                return new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("Is a directory");
                    }
                };
            }
            byte[] bytes = data(file, name);
            return new ByteArrayInputStream(bytes) {
                @Override
                public synchronized int read(byte[] target, int offset, int length) {
                    return path.equals(writtenPath) ? -1 : super.read(target, offset, length);
                }

                @Override
                public synchronized byte[] readNBytes(int length) throws IOException {
                    return path.equals(writtenPath) ? new byte[0] : super.readNBytes(length);
                }
            };
        }

        OutputStream write(Path name) throws IOException {
            Path path = resolve(name);
            Path parent = path.getParent();
            Fixture file = files.get(path);
            if (file != null && file.kind().equals("directory")) {
                throw new AccessDeniedException(name.toString());
            }
            if (parent != null && !parent.equals(path.getRoot()) && !isDirectory(parent)) {
                throw new NoSuchFileException(name.toString());
            }
            previousOutput = file == null ? null : data(file, name);
            writtenPath = path;
            written = new ByteArrayOutputStream();
            return written;
        }

        private boolean isDirectory(Path path) {
            Fixture entry = files.get(path);
            return entry != null ? entry.kind().equals("directory")
                    : files.keySet().stream().anyMatch(name -> !name.equals(path) && name.startsWith(path));
        }

        private Path resolve(Path name) throws FileSystemLoopException {
            Set<Path> visited = new HashSet<>();
            Path path = name.normalize();
            while (visited.add(path)) {
                Fixture file = files.get(path);
                if (file == null || !file.kind().equals("symlink")) {
                    return path;
                }
                path = path.resolveSibling(file.link_target()).normalize();
            }
            throw new FileSystemLoopException(name.toString());
        }

        private static byte[] data(Fixture file, Path name) throws IOException {
            if (!file.kind().equals("file")) {
                throw new IOException("Not a sequential fixture: " + name);
            }
            if (file.data_hex() == null) {
                throw new AccessDeniedException(name.toString());
            }
            return HEX.parseHex(file.data_hex());
        }
    }

    private DifferentialAdapter() {}
}
