package com.rometools.rome.io.impl;

import java.nio.charset.StandardCharsets;

/*
 * Copyright 2004 Sun Microsystems, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

/**
 * Encodes/decodes byte arrays and Strings into/from a base 64 String.
 */
public class Base64 {

    /**
     * Encodes a String into a base 64 String.
     * <p>
     *
     * @param s String to encode.
     * @return encoded string.
     *
     */
    public static String encode(final String s) {
        return new String(encode(s.getBytes()));
    }

    /**
     * Decodes a base 64 String into a String.
     * <p>
     *
     * @param s String to decode.
     * @return encoded string.
     * @throws java.lang.IllegalArgumentException thrown if the given byte array was not valid
     *             com.rometools.rome.io.impl.Base64 encoding.
     *
     */
    public static String decode(final String s) throws IllegalArgumentException {
        return new String(decode(s.getBytes()));
    }

    /**
     * Encodes a byte array into a base 64 byte array.
     * <p>
     *
     * @param data byte array to encode.
     * @return encoded byte array.
     *
     */
    public static byte[] encode(final byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException("Cannot encode null");
        }
        return java.util.Base64.getEncoder().encode(data);
    }

    /**
     * Decodes a base 64 byte array. Characters outside of the base 64 alphabet (e.g. line breaks,
     * indentation or padding characters at an arbitrary position) are ignored, a missing padding is
     * tolerated.
     * <p>
     *
     * @param data byte array to decode.
     * @return decoded byte array.
     * @throws java.lang.IllegalArgumentException thrown if the given byte array was not valid
     *             com.rometools.rome.io.impl.Base64 encoding.
     *
     */
    public static byte[] decode(final byte[] data) {
        if (data == null) {
            throw new IllegalArgumentException("Cannot decode null");
        }
        // ISO-8859-1 maps every byte to exactly one character, so no data is lost by this conversion
        final String encoded = new String(data, StandardCharsets.ISO_8859_1);

        // The MIME decoder ignores all characters outside of the base 64 alphabet, but it rejects
        // padding characters at the wrong position. They are therefore removed beforehand.
        final String withoutPadding = encoded.replace("=", "");

        return java.util.Base64.getMimeDecoder().decode(withoutPadding);
    }

}
