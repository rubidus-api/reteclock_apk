package com.reteclock.core;

/** What a prepared picture's file is called, and which one to play when the exact one is missing. */
public final class PackNames {

    private PackNames() {
    }

    /** The picture, the screen's longer edge and the quality step, all in the name. */
    public static String of(String image, int edge, int step) {
        return image + "." + edge + "." + ImageQuality.tag(step) + ".pack";
    }

    /**
     * The file to play: the exact one, or else the same picture at the same step made for a screen a
     * little shorter. Before 0.67.0 the navigation bar was left out of the size (RFC-0020, finding
     * 10), and such a file is good until the settings make the new one. Null when there is none.
     */
    public static String playable(String[] names, String image, int edge, int step) {
        String exact = of(image, edge, step);
        String head = image + ".";
        String tail = "." + ImageQuality.tag(step) + ".pack";
        String best = null;
        int bestEdge = 0;
        if (names == null) {
            return null;
        }
        for (String name : names) {
            if (name.equals(exact)) {
                return name;
            }
            if (!name.startsWith(head) || !name.endsWith(tail)
                    || name.length() <= head.length() + tail.length()) {
                continue;
            }
            int made;
            try {
                made = Integer.parseInt(
                        name.substring(head.length(), name.length() - tail.length()));
            } catch (NumberFormatException another) {
                continue;
            }
            if (made < edge && made >= edge * 4 / 5 && made > bestEdge) {
                best = name;
                bestEdge = made;
            }
        }
        return best;
    }
}
