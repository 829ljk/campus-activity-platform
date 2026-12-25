package com.campus.activity.model;

public final class Campus {
    private Campus() {}

    public static String infer(String location) {
        if (location == null) return null;
        String text = location.replace(" ", "");
        boolean putuo = text.contains("普陀") || text.contains("共青场") || text.contains("中北校区") || text.contains("中山北路3663");
        boolean minhang = text.contains("闵行") || text.contains("东川路500");
        boolean lingang = text.contains("临港");
        if ((putuo ? 1 : 0) + (minhang ? 1 : 0) + (lingang ? 1 : 0) != 1) return null;
        return putuo ? "普陀" : minhang ? "闵行" : "临港";
    }
}
