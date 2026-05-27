/**
 * Author: Jonathan Vu, Harman Sandhu, MINGCHUN KAO
 */
import java.io.ByteArrayOutputStream;

public class LZW {

	static final int RESTART = 256;

	private static final int MIN_BITS = 9;
	private static final int MAX_BITS = 16;
	private static final int MAX_CODES = 1 << MAX_BITS;

    private int totalCodes = 0;
    private double occupancyAtReset = 0.0;
    private double averageEvictions = 0.0;

    private int totalBits = 0;
    private int maxEvictions = 0;

    // Getters for Main.java
    public int getTotalCodes() { return totalCodes; }
    public double getOccupancyAtReset() { return occupancyAtReset; }
    public double getAverageEvictions() { return averageEvictions; }

    public int getTotalBits() { return totalBits; }       // 新增
    public int getMaxEvictions() { return maxEvictions; } // 新增

	public LZW() {
	}

	public byte[] compress(String fullText) {
        totalCodes = 0;
        totalBits = 0;
        occupancyAtReset = 0.0;
        averageEvictions = 0.0;
		if (fullText == null || fullText.length() == 0) {
			return new byte[0];
		}

		MyCuckooTable<String, Integer> dict = new MyCuckooTable<>();
		initCompressDict(dict);

		int codeBits = MIN_BITS;
		int nextCode = RESTART + 1;

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		long bitBuf = 0L;
		int bitCount = 0;

		String w = "";

		for (int i = 0; i < fullText.length(); i++) {
			char c = fullText.charAt(i);
			String wc = w + c;

			Integer codeWC = dict.get(wc);
			if (codeWC != null) {
				w = wc;
				continue;
			}

			int code = w.isEmpty() ? (c & 0xFF) : dict.get(w);
			long v = code & 0xFFFF_FFFFL;
            totalCodes++;
            totalBits += codeBits;

			bitBuf |= (v << bitCount);
			bitCount += codeBits;

			while (bitCount >= 8) {
				out.write((byte)(bitBuf & 0xFF));
				bitBuf >>>= 8;
				bitCount -= 8;
			}

            // when dic reach 16 bits (65536)
            if (nextCode == MAX_CODES) {
                occupancyAtReset = dict.getOccupancyPercent();
                averageEvictions = dict.getAverageEvictions();

                long restartCode = RESTART;
                totalCodes++;
                totalBits += codeBits;

                bitBuf |= (restartCode << bitCount);
                bitCount += codeBits;

                while (bitCount >= 8) {
                    out.write((byte) (bitBuf & 0xFF));
                    bitBuf >>>= 8;
                    bitCount -= 8;
                }

                dict.reset();
                initCompressDict(dict);
                codeBits = MIN_BITS;
                nextCode = RESTART + 1;

                w = "" + c;
                continue;
            }
			boolean ok = dict.put(wc, nextCode);

			if (ok) {
				nextCode++;
				if (codeBits < MAX_BITS && nextCode == (1 << codeBits)) {
					codeBits++;
				}
			} else {
                occupancyAtReset = dict.getOccupancyPercent();
                averageEvictions = dict.getAverageEvictions();

                if (codeBits < MAX_BITS && nextCode == ((1 << codeBits) - 1)) {
                    codeBits++;
                }
				v = RESTART;
                totalCodes++;
                totalBits += codeBits;
				bitBuf |= (v << bitCount);
				bitCount += codeBits;

				while (bitCount >= 8) {
					out.write((byte)(bitBuf & 0xFF));
					bitBuf >>>= 8;
					bitCount -= 8;
				}

				dict.reset();
				initCompressDict(dict);
				codeBits = MIN_BITS;
				nextCode = RESTART + 1;
			}

			w = "" + c;
		}

		if (!w.isEmpty()) {
			int code = dict.get(w);
			long v = code & 0xFFFF_FFFFL;
            totalCodes++;
            totalBits += codeBits;

			bitBuf |= (v << bitCount);
			bitCount += codeBits;

			while (bitCount >= 8) {
				out.write((byte)(bitBuf & 0xFF));
				bitBuf >>>= 8;
				bitCount -= 8;
			}
		}

		while (bitCount > 0) {
			out.write((byte)(bitBuf & 0xFF));
			bitBuf >>>= 8;
			bitCount -= 8;
		}

        this.maxEvictions = dict.getMaxEvictions();
        this.averageEvictions = dict.getAverageEvictions();

		return out.toByteArray();
	}

	public String decompress(byte[] compressed) {
		if (compressed == null || compressed.length == 0) {
			return "";
		}

		String[] codeToStr = new String[MAX_CODES];
		//MyCuckooTable<String, Integer> dict = new MyCuckooTable<>();
		initDecompressDict(codeToStr);

		int codeBits = MIN_BITS;
		int nextCode = RESTART + 1;

		int idx = 0;
		long bitBuf = 0L;
		int bitCount = 0;

		StringBuilder out = new StringBuilder();
		String prev = null;

		while (true) {
			while (bitCount < codeBits) {
				if (idx >= compressed.length) {
					return out.toString();
				}
				bitBuf |= ((long)(compressed[idx] & 0xFF)) << bitCount;
				bitCount += 8;
				idx++;
			}

			int mask = (codeBits == 16) ? 0xFFFF : ((1 << codeBits) - 1);
			int code = (int)(bitBuf & mask);
			bitBuf >>>= codeBits;
			bitCount -= codeBits;

			if (code == RESTART) {
                codeToStr = new String[MAX_CODES];
                initDecompressDict(codeToStr);
                codeBits = MIN_BITS;
                nextCode = RESTART + 1;
                prev = null;
                continue;
			}

			String entry;
			if (code < nextCode && codeToStr[code] != null) {
				entry = codeToStr[code];
			} else if (code == nextCode && prev != null) {
				entry = prev + prev.charAt(0);
			} else {
				throw new RuntimeException("Bad LZW code: " + code);
			}

			out.append(entry);

            if (prev != null && nextCode < MAX_CODES) {
                String newStr = prev + entry.charAt(0);
                codeToStr[nextCode] = newStr;
                nextCode++;

                if (codeBits < MAX_BITS && nextCode == ((1 << codeBits)-1)) {
                    codeBits++;
                }
            }

			prev = entry;
		}
	}

	private void initCompressDict(MyCuckooTable<String, Integer> dict) {
		for (int i = 0; i < 256; i++) {
			dict.put("" + (char)i, i);
		}
		dict.put("", RESTART);
	}

	private void initDecompressDict(String[] codeToStr) {
        for (int i = 0; i < 256; i++) {
            codeToStr[i] = "" + (char)i;
        }
        codeToStr[RESTART] = "";
	}
}
