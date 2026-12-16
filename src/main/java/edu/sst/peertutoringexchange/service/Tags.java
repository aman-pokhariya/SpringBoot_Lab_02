package edu.sst.peertutoringexchange.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class Tags {
    private Tags() {}

    static Set<String> normalize(List<String> tags) {
        Set<String> result = new HashSet<>();
        for (String tag : tags) {
            result.add(tag.strip().toLowerCase(Locale.ROOT));
        }
        return result;
    }
}
