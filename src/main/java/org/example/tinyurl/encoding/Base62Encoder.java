package org.example.tinyurl.encoding;

/**
 * Fixed-width Base62 (0-9, A-Z, a-z) encoding for sequential ids.
 */
public final class Base62Encoder {

  private static final String ALPHABET =
      "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
  private static final int BASE = ALPHABET.length();
  /** Maximum value representable in exactly 7 Base62 characters: 62^7 - 1. */
  public static final long MAX_ENCODABLE_ID = pow62(7) - 1;

  private static long pow62(int exp) {
	long r = 1;
	for (int i = 0; i < exp; i++) {
	  r *= BASE;
	}
	return r;
  }

  private Base62Encoder() {}

  /**
   * Encodes a non-negative id into exactly 7 Base62 characters (zero-padded with '0').
   *
   * @throws IllegalArgumentException if id is negative or larger than {@link #MAX_ENCODABLE_ID}
   */
  public static String encode(long id) {
	if (id < 0 || id > MAX_ENCODABLE_ID) {
	  throw new IllegalArgumentException(
		  "id must be in [0, " + MAX_ENCODABLE_ID + "], got: " + id);
	}
	char[] out = new char[7];
	long n = id;
	for (int i = 6; i >= 0; i--) {
	  out[i] = ALPHABET.charAt((int) (n % BASE));
	  n /= BASE;
	}
	return new String(out);
  }
}
