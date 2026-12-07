package com.vahan.oneops.project;

import java.time.LocalDate;
import java.util.List;

/** Order numbers like ORD/001/2026-27: a running number per financial year (April to March). */
final class OrderNumbers {

    private OrderNumbers() {
    }

    /** 2026-11-27 gives "2026-27"; 2027-02-10 also gives "2026-27". */
    static String financialYear(LocalDate date) {
        int start = date.getMonthValue() >= 4 ? date.getYear() : date.getYear() - 1;
        return start + "-" + String.format("%02d", (start + 1) % 100);
    }

    static String format(int number, String financialYear) {
        return "ORD/" + String.format("%03d", number) + "/" + financialYear;
    }

    /** One more than the highest number already used in that financial year; 1 when there is none. */
    static int next(List<String> existing, String financialYear) {
        int highest = 0;
        for (String o : existing) {
            String[] parts = o == null ? new String[0] : o.split("/");
            if (parts.length == 3 && parts[0].equals("ORD") && parts[2].equals(financialYear)) {
                try {
                    highest = Math.max(highest, Integer.parseInt(parts[1]));
                } catch (NumberFormatException ignored) {
                    // not one of ours; skip it
                }
            }
        }
        return highest + 1;
    }
}
