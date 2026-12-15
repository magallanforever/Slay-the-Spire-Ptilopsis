package Ptilopsis.cards;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.ToIntFunction;

public final class DrawPileOrderTest {
    private static final ToIntFunction<String> LABELED_COST = value -> value.charAt(0) - '0';

    public static void main(String[] args) {
        assertSort(new int[]{}, 0, new int[]{});
        assertSort(new int[]{1}, 0, new int[]{1});
        assertSort(new int[]{0, 1, 2}, 0, new int[]{0, 1, 2});
        assertSort(new int[]{2, 1, 0}, 3, new int[]{0, 1, 2});
        assertSort(new int[]{2, 0, 1, 1}, 3, new int[]{0, 1, 1, 2});
        assertSort(new int[]{1, 1, 1}, 0, new int[]{1, 1, 1});
        assertSort(new int[]{Integer.MAX_VALUE, 2, 0}, 3, new int[]{0, 2, Integer.MAX_VALUE});

        List<String> topFirst = Arrays.asList("1-first", "0-first", "1-second", "0-second");
        List<String> stored = new ArrayList<>(topFirst);
        Collections.reverse(stored);
        int inversions = DrawPileOrder.sortAndCountInversions(stored, LABELED_COST);
        check(inversions == 3, "equal-cost cards should not add inversions");
        List<String> drawn = new ArrayList<>();
        while (!stored.isEmpty()) {
            drawn.add(stored.remove(stored.size() - 1));
        }
        check(drawn.equals(Arrays.asList("0-first", "0-second", "1-first", "1-second")),
                "equal-cost cards must preserve their original draw order");

        testAscendingCheck();
        testSortTop();
        testDistinctCosts();
        testInsertAscending();
        testPartition();
        testDescendingSort();
        testFindLowestCost();
        System.out.println("draw_pile_order_ok");
    }

    private static void testAscendingCheck() {
        check(DrawPileOrder.isSortedAscending(Collections.<Integer>emptyList(), Integer::intValue),
                "an empty pile is sorted");
        check(DrawPileOrder.isSortedAscending(Collections.singletonList(5), Integer::intValue),
                "a singleton is sorted");
        check(DrawPileOrder.isSortedAscending(Arrays.asList(Integer.MAX_VALUE, 2, 2, 0), Integer::intValue),
                "ties and the maximum cost allow nondecreasing draws");
        List<Integer> unsorted = Arrays.asList(2, 0, 1);
        check(!DrawPileOrder.isSortedAscending(unsorted, Integer::intValue), "one inversion breaks ascending order");
        check(unsorted.equals(Arrays.asList(2, 0, 1)), "checking order does not mutate the pile");
    }

    private static void testSortTop() {
        List<String> stored = Arrays.asList("0-bottom", "9-bottom", "1-second", "0-top", "1-first", "2-top");
        check(DrawPileOrder.sortTopAndCountInversions(stored, 4, LABELED_COST) == 4,
                "count only inversions among the 4 top cards");
        check(stored.equals(Arrays.asList("0-bottom", "9-bottom", "2-top", "1-second", "1-first", "0-top")),
                "sort the top stably and leave the bottom at its original indices");
        check(DrawPileOrder.sortTopAndCountInversions(stored, 4, LABELED_COST) == 0,
                "a repeated local sort finds no inversions");

        List<Integer> shortPile = Arrays.asList(0, 2);
        for (int count : new int[]{-1, 0, 1}) {
            check(DrawPileOrder.sortTopAndCountInversions(shortPile, count, Integer::intValue) == 0
                    && shortPile.equals(Arrays.asList(0, 2)), "fewer than 2 selected cards leaves the pile intact");
        }
        check(DrawPileOrder.sortTopAndCountInversions(shortPile, 8, Integer::intValue) == 1
                && shortPile.equals(Arrays.asList(2, 0)), "clamp the selection to pile size");
        check(DrawPileOrder.sortTopAndCountInversions(Collections.<Integer>emptyList(), 8, Integer::intValue) == 0,
                "an empty pile has no local inversions");
    }

    private static void testDistinctCosts() {
        check(DrawPileOrder.countDistinctCosts(Collections.<Integer>emptyList(), Integer::intValue) == 0,
                "an empty pile has no cost categories");
        check(DrawPileOrder.countDistinctCosts(Arrays.asList("1-A", "1-B", "0-C", "1-D"), LABELED_COST) == 2,
                "distinctness depends on the supplied cost, not card identity");
        List<Integer> costs = Arrays.asList(Integer.MAX_VALUE, 0, 2, 0, Integer.MAX_VALUE);
        check(DrawPileOrder.countDistinctCosts(Collections.unmodifiableList(costs), Integer::intValue) == 3,
                "zero and X each count once");
    }

    private static void testInsertAscending() {
        List<Integer> pile = new ArrayList<>();
        for (int cost : new int[]{2, 0, 4, 1, 2, Integer.MAX_VALUE}) {
            DrawPileOrder.insertAscending(pile, cost, Integer::intValue);
            check(DrawPileOrder.isSortedAscending(pile, Integer::intValue), "sorted after inserting " + cost);
        }
        check(pile.equals(Arrays.asList(Integer.MAX_VALUE, 4, 2, 2, 1, 0)),
                "insert at the top, middle and bottom, with X drawn last");

        List<String> ties = new ArrayList<>(Arrays.asList("3-bottom", "1-second", "1-first", "0-top"));
        DrawPileOrder.insertAscending(ties, "1-new", LABELED_COST);
        check(ties.equals(Arrays.asList("3-bottom", "1-new", "1-second", "1-first", "0-top")),
                "draw the new card after all existing ties");
        List<Integer> unsorted = new ArrayList<>(Arrays.asList(5, 0, 3, 1));
        DrawPileOrder.insertAscending(unsorted, 2, Integer::intValue);
        check(unsorted.equals(Arrays.asList(5, 0, 3, 2, 1)),
                "stop at the first higher cost from the top without sorting the rest");
    }

    private static void testPartition() {
        List<String> stored = Arrays.asList("1-last", "2-equal", "3-high", "0-cheapest", "1-first", "2-pivot");
        DrawPileOrder.partitionByTopPivot(stored, LABELED_COST);
        check(stored.equals(Arrays.asList("2-equal", "3-high", "2-pivot", "1-last", "0-cheapest", "1-first")),
                "pivot precedes equal and higher costs, and both partitions retain draw order");

        List<Integer> empty = Collections.emptyList();
        DrawPileOrder.partitionByTopPivot(empty, Integer::intValue);
        List<Integer> one = Collections.singletonList(1);
        DrawPileOrder.partitionByTopPivot(one, Integer::intValue);
        check(empty.isEmpty() && one.equals(Collections.singletonList(1)), "short piles stay intact");

        List<Integer> highestPivot = Arrays.asList(1, 0, Integer.MAX_VALUE);
        DrawPileOrder.partitionByTopPivot(highestPivot, Integer::intValue);
        check(highestPivot.equals(Arrays.asList(Integer.MAX_VALUE, 1, 0)), "all lower cards move above a maximum pivot");
        List<Integer> lowestPivot = Arrays.asList(2, 1, 0);
        DrawPileOrder.partitionByTopPivot(lowestPivot, Integer::intValue);
        check(lowestPivot.equals(Arrays.asList(2, 1, 0)), "minimum pivot stays at the top");
    }

    private static void testDescendingSort() {
        List<String> stored = Arrays.asList("1-second", "3-second", "3-first", "0-top", "1-first");
        DrawPileOrder.sortDescending(stored, LABELED_COST);
        check(stored.equals(Arrays.asList("0-top", "1-second", "1-first", "3-second", "3-first")),
                "higher costs draw first and equal costs preserve draw order");
        List<Integer> maxCost = Arrays.asList(Integer.MAX_VALUE, 2, 0);
        DrawPileOrder.sortDescending(maxCost, Integer::intValue);
        check(maxCost.equals(Arrays.asList(0, 2, Integer.MAX_VALUE)), "maximum cost draws first");
        DrawPileOrder.sortDescending(Collections.<Integer>emptyList(), Integer::intValue);
        DrawPileOrder.sortDescending(Collections.singletonList(1), Integer::intValue);
    }

    private static void testFindLowestCost() {
        check(DrawPileOrder.findLowestCostIndexFromTop(Collections.<Integer>emptyList(), Integer::intValue) == -1,
                "empty piles have no lowest-cost index");
        check(DrawPileOrder.findLowestCostIndexFromTop(Collections.singletonList(2), Integer::intValue) == 0,
                "the only card is at index zero");
        check(DrawPileOrder.findLowestCostIndexFromTop(Arrays.asList(0, 3, 0, 2), Integer::intValue) == 2,
                "choose the nearer tied minimum without confusing storage index and draw position");
        check(DrawPileOrder.findLowestCostIndexFromTop(
                Arrays.asList(Integer.MAX_VALUE, Integer.MAX_VALUE), Integer::intValue) == 1,
                "a pile of only highest-cost cards still has a closest minimum");
    }

    private static void assertSort(int[] topFirst, int expectedInversions, int[] expectedDrawOrder) {
        List<Integer> stored = new ArrayList<>();
        for (int i = topFirst.length - 1; i >= 0; i--) {
            stored.add(topFirst[i]);
        }
        int counted = DrawPileOrder.countInversions(Collections.unmodifiableList(stored), Integer::intValue);
        check(counted == expectedInversions, "wrong read-only inversion count for " + Arrays.toString(topFirst));
        int inversions = DrawPileOrder.sortAndCountInversions(stored, Integer::intValue);
        check(inversions == expectedInversions, "wrong inversion count for " + Arrays.toString(topFirst));
        for (int expected : expectedDrawOrder) {
            int next = stored.remove(stored.size() - 1);
            check(next == expected, "draw pile returned the wrong next card");
        }
        check(stored.isEmpty(), "sorting lost or duplicated cards");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
