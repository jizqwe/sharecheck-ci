package dev.sharecheck;

record Bill(long total, int people, long[] shares) {
    static Bill split(long total, int people) {
        if (total < 1 || people < 1 || people > 100)
            throw new IllegalArgumentException("Invalid bill");
        long[] shares = new long[people];
        for (int i = 0; i < people; i++)
            shares[i] = total / people + (i < total % people ? 1 : 0);
        return new Bill(total, people, shares);
    }
}
