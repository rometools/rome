package com.rometools.rome.io.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.nio.charset.StandardCharsets;

import org.junit.Test;

public class Base64Test {

    private static final String EXPECTED = "Example <b>Atom</b>";

    private static String decode(final String s) {
        return new String(Base64.decode(s.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
    }

    @Test
    public void decodesPaddedInput() {
        assertThat(decode("RXhhbXBsZSA8Yj5BdG9tPC9iPg==")).isEqualTo(EXPECTED);
    }

    @Test
    public void decodesUnpaddedInput() {
        assertThat(decode("RXhhbXBsZSA8Yj5BdG9tPC9iPg")).isEqualTo(EXPECTED);
    }

    @Test
    public void decodesEmptyInput() {
        assertThat(Base64.decode(new byte[0])).isEmpty();
        assertThat(Base64.decode("\n  \r\n".getBytes(StandardCharsets.UTF_8))).isEmpty();
    }

    @Test
    public void ignoresSurroundingWhitespace() {
        assertThat(decode("\n    RXhhbXBsZSA8Yj5BdG9tPC9iPg==\n  ")).isEqualTo(EXPECTED);
    }

    @Test
    public void ignoresLineBreaksInside() {
        assertThat(decode("RXhhbXBs\n   ZSA8Yj5B\r\n   dG9tPC9i\nPg==")).isEqualTo(EXPECTED);
    }

    @Test
    public void ignoresTabsAndSpacesInsideGroups() {
        assertThat(decode("RX hh\tbXB sZSA8Yj5BdG9tPC9iPg==")).isEqualTo(EXPECTED);
    }

    @Test
    public void ignoresNonAsciiBytes() {
        assertThat(decode("RXhhbXBsZSA8Yj5BädG9tPC9iPg==")).isEqualTo(EXPECTED);

        final byte[] input = "RXhhbXBsZSA8Yj5BdG9tPC9iPg==".getBytes(StandardCharsets.UTF_8);
        final byte[] withNegativeByte = new byte[input.length + 1];
        System.arraycopy(input, 0, withNegativeByte, 0, 4);
        withNegativeByte[4] = (byte) 0xFF;
        System.arraycopy(input, 4, withNegativeByte, 5, input.length - 4);
        assertThat(new String(Base64.decode(withNegativeByte), StandardCharsets.UTF_8)).isEqualTo(EXPECTED);
    }

    @Test
    public void toleratesMisplacedPadding() {
        assertThat(decode("RXhhbXBsZSA8Yj5B=dG9tPC9iPg")).isEqualTo(EXPECTED);
    }

    @Test
    public void decodesPlusAndSlash() {
        // 0xFB 0xFF 0xBF is "+/+/" in the standard alphabet
        assertThat(Base64.decode("+/+/".getBytes(StandardCharsets.UTF_8))).containsExactly((byte) 0xFB, (byte) 0xFF, (byte) 0xBF);
    }

    @Test
    public void rejectsDanglingCharacter() {
        assertThatIllegalArgumentException().isThrownBy(() -> decode("RXhhb"));
    }

    @Test
    public void rejectsDanglingCharacterAfterWhitespaceIsRemoved() {
        assertThatIllegalArgumentException().isThrownBy(() -> decode("RXhh\n  b\n"));
    }

    @Test
    public void rejectsNullOnDecode() {
        assertThatIllegalArgumentException().isThrownBy(() -> Base64.decode((byte[]) null));
    }

    @Test
    public void rejectsNullOnEncode() {
        assertThatIllegalArgumentException().isThrownBy(() -> Base64.encode((byte[]) null));
    }

    @Test
    public void encodesWithoutLineBreaks() {
        final String encoded = new String(Base64.encode(new byte[300]), StandardCharsets.US_ASCII);
        assertThat(encoded).hasSize(400).doesNotContain("\n", "\r");
    }

    @Test
    public void encodesKnownValues() {
        assertThat(Base64.encode("")).isEmpty();
        assertThat(Base64.encode("f")).isEqualTo("Zg==");
        assertThat(Base64.encode("fo")).isEqualTo("Zm8=");
        assertThat(Base64.encode("foo")).isEqualTo("Zm9v");
        assertThat(Base64.encode("foob")).isEqualTo("Zm9vYg==");
        assertThat(Base64.encode("fooba")).isEqualTo("Zm9vYmE=");
        assertThat(Base64.encode("foobar")).isEqualTo("Zm9vYmFy");
    }

    @Test
    public void decodesStringsWithLineBreaks() {
        assertThat(Base64.decode("Zm9v\r\nYmFy\n")).isEqualTo("foobar");
    }

}
