package com.crashink.updater;

import java.util.ArrayList;
import java.util.List;

final class AddressHistory {
    private AddressHistory() {}

    static String normalize(String value) {
        if (value == null) return null;
        String[] parts = value.trim().split("\\.", -1);
        if (parts.length != 4) return null;
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (!part.matches("[0-9]{1,3}")) return null;
            int octet = Integer.parseInt(part);
            if (octet > 255) return null;
            if (result.length() > 0) result.append('.');
            result.append(octet);
        }
        return result.toString();
    }

    static ArrayList<String> load(String saved) {
        ArrayList<String> result = new ArrayList<>();
        for (String value : saved.split(",")) {
            String ip = normalize(value);
            if (ip != null && !result.contains(ip) && result.size() < 8) result.add(ip);
        }
        return result;
    }

    static ArrayList<String> matching(List<String> saved, CharSequence constraint) {
        String query = constraint == null ? "" : constraint.toString().trim();
        ArrayList<String> result = new ArrayList<>();
        for (String ip : saved) if (ip.contains(query)) result.add(ip);
        return result;
    }

    static void remember(List<String> saved, String value) {
        String ip = normalize(value);
        if (ip == null) return;
        saved.remove(ip);
        saved.add(0, ip);
        while (saved.size() > 8) saved.remove(saved.size() - 1);
    }
}
