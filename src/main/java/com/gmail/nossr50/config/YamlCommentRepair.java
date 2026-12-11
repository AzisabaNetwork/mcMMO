package com.gmail.nossr50.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/**
 * Undoes the comment duplication of old mcMMO versions.
 * <p>
 * Configs used to be saved on every startup with their comments, and Bukkit's comment handling
 * could write a comment block once more on each save (mcMMO issue #4702). Over months a config
 * grows to megabytes of the same comments, and parsing it makes startup slow. This collapses a
 * run of comment lines that is one block repeated over and over back to that block.
 */
final class YamlCommentRepair {
    private YamlCommentRepair() {
    }

    /**
     * Collapses repeated comment blocks.
     *
     * @param text the YAML document
     * @return the document with each repeated comment block kept once; the same instance when
     *         there was nothing to collapse
     */
    static @NotNull String collapseRepeatedComments(@NotNull String text) {
        final String[] lines = text.split("\n", -1);
        final List<String> result = new ArrayList<>(lines.length);
        boolean changed = false;

        int i = 0;
        while (i < lines.length) {
            if (!isCommentOrBlank(lines[i])) {
                result.add(lines[i++]);
                continue;
            }
            int end = i;
            while (end < lines.length && isCommentOrBlank(lines[end])) {
                end++;
            }
            final int period = repeatingPeriod(lines, i, end);
            if (period > 0) {
                result.addAll(Arrays.asList(lines).subList(i, i + period));
                changed = true;
            } else {
                result.addAll(Arrays.asList(lines).subList(i, end));
            }
            i = end;
        }

        return changed ? String.join("\n", result) : text;
    }

    /**
     * @return the length of the block that lines[from, to) repeats, or 0 when it is not a
     *         repetition worth collapsing
     */
    private static int repeatingPeriod(String[] lines, int from, int to) {
        final int length = to - from;
        for (int period = 1; period <= length / 2; period++) {
            if (length % period != 0 || !hasComment(lines, from, from + period)) {
                continue;
            }
            // a pair of one-line banners ("#####" twice) is formatting, not duplication
            if (period == 1 && length == 2) {
                continue;
            }
            if (repeats(lines, from, to, period)) {
                return period;
            }
        }
        return 0;
    }

    private static boolean repeats(String[] lines, int from, int to, int period) {
        for (int j = from + period; j < to; j++) {
            if (!lines[j].equals(lines[j - period])) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasComment(String[] lines, int from, int to) {
        for (int j = from; j < to; j++) {
            if (!lines[j].isBlank()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCommentOrBlank(String line) {
        final String trimmed = line.strip();
        return trimmed.isEmpty() || trimmed.startsWith("#");
    }
}
