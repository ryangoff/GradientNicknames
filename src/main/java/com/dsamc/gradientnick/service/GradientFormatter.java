package com.dsamc.gradientnick.service;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GradientFormatter {
    private static final char SECTION = '\u00A7';
    private static final Pattern AMPERSAND_HEX_PATTERN = Pattern.compile("(?i)&?#([0-9A-F]{6})");
    private static final Pattern ALT_HEX_PATTERN = Pattern.compile("(?i)&x(&[0-9A-F]){6}");

    public String apply(List<String> hexColors, String input) {
        String stripped = stripFormatting(input);
        if (stripped.isBlank()) {
            return "";
        }
        if (hexColors.size() == 1) {
            return toLegacyHex(parseColor(hexColors.getFirst())) + stripped;
        }

        List<Color> palette = new ArrayList<>();
        for (String hexColor : hexColors) {
            palette.add(parseColor(hexColor));
        }

        StringBuilder output = new StringBuilder();
        int visibleCharacters = stripped.codePointCount(0, stripped.length());
        int index = 0;

        for (int offset = 0; offset < stripped.length(); ) {
            int codePoint = stripped.codePointAt(offset);
            String character = new String(Character.toChars(codePoint));
            double progress = visibleCharacters <= 1 ? 0.0D : (double) index / (visibleCharacters - 1);
            output.append(toLegacyHex(sampleColor(palette, progress))).append(character);
            offset += Character.charCount(codePoint);
            index++;
        }

        return output.toString();
    }

    public String normalizeFormattedInput(String input) {
        String normalized = input;

        Matcher ampersandHexMatcher = AMPERSAND_HEX_PATTERN.matcher(normalized);
        StringBuffer hexOutput = new StringBuffer();
        while (ampersandHexMatcher.find()) {
            ampersandHexMatcher.appendReplacement(
                hexOutput,
                Matcher.quoteReplacement(toLegacyHex(parseColor(ampersandHexMatcher.group(1))))
            );
        }
        ampersandHexMatcher.appendTail(hexOutput);
        normalized = hexOutput.toString();

        Matcher altHexMatcher = ALT_HEX_PATTERN.matcher(normalized);
        StringBuffer altOutput = new StringBuffer();
        while (altHexMatcher.find()) {
            String token = altHexMatcher.group();
            StringBuilder hex = new StringBuilder(6);
            for (int index = 2; index < token.length(); index += 2) {
                hex.append(token.charAt(index + 1));
            }
            altHexMatcher.appendReplacement(altOutput, Matcher.quoteReplacement(toLegacyHex(parseColor(hex.toString()))));
        }
        altHexMatcher.appendTail(altOutput);
        normalized = altOutput.toString();

        return normalized.replace('&', SECTION);
    }

    public String stripFormatting(String input) {
        return input
            .replaceAll("(?i)&?#[0-9A-F]{6}", "")
            .replaceAll("(?i)&x(&[0-9A-F]){6}", "")
            .replaceAll("(?i)[&" + SECTION + "][0-9A-FK-ORX]", "")
            .replace(String.valueOf(SECTION), "");
    }

    private Color sampleColor(List<Color> palette, double progress) {
        double scaled = progress * (palette.size() - 1);
        int startIndex = Math.min((int) Math.floor(scaled), palette.size() - 1);
        int endIndex = Math.min(startIndex + 1, palette.size() - 1);
        double localProgress = scaled - startIndex;

        Color start = palette.get(startIndex);
        Color end = palette.get(endIndex);

        int red = (int) Math.round(start.getRed() + ((end.getRed() - start.getRed()) * localProgress));
        int green = (int) Math.round(start.getGreen() + ((end.getGreen() - start.getGreen()) * localProgress));
        int blue = (int) Math.round(start.getBlue() + ((end.getBlue() - start.getBlue()) * localProgress));
        return new Color(red, green, blue);
    }

    private Color parseColor(String input) {
        String normalized = input.startsWith("#") ? input.substring(1) : input;
        return new Color(Integer.parseInt(normalized, 16));
    }

    private String toLegacyHex(Color color) {
        String hex = String.format("%06X", color.getRGB() & 0xFFFFFF);
        StringBuilder output = new StringBuilder().append(SECTION).append('x');
        for (char character : hex.toCharArray()) {
            output.append(SECTION).append(character);
        }
        return output.toString();
    }
}
