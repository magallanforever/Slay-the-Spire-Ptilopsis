package Ptilopsis.cards;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

/** The last element is the top card and is drawn first. */
public final class DrawPileOrder {
    private DrawPileOrder() {
    }

    static <T> int sortAndCountInversions(List<T> bottomToTop, ToIntFunction<T> cost) {
        return sortTopAndCountInversions(bottomToTop, bottomToTop.size(), cost);
    }

    public static <T> boolean isSortedAscending(List<T> bottomToTop, ToIntFunction<T> cost) {
        for (int top = bottomToTop.size() - 1; top > 0; top--) {
            if (!isNondecreasing(bottomToTop.get(top), bottomToTop.get(top - 1), cost)) {
                return false;
            }
        }
        return true;
    }

    static <T> boolean isNondecreasing(T firstDrawn, T nextDrawn, ToIntFunction<T> cost) {
        return cost.applyAsInt(firstDrawn) <= cost.applyAsInt(nextDrawn);
    }

    static <T> int sortTopAndCountInversions(List<T> bottomToTop, int topCount, ToIntFunction<T> cost) {
        int count = Math.min(topCount, bottomToTop.size());
        if (count < 2) {
            return 0;
        }
        List<T> topCards = bottomToTop.subList(bottomToTop.size() - count, bottomToTop.size());
        int inversions = countInversions(topCards, cost);
        // Reverse the comparator for storage order, preserving the draw order of ties.
        topCards.sort(Comparator.comparingInt(cost).reversed());
        return inversions;
    }

    static <T> int countInversions(List<T> bottomToTop, ToIntFunction<T> cost) {
        int inversions = 0;
        for (int top = bottomToTop.size() - 1; top > 0; top--) {
            for (int below = top - 1; below >= 0; below--) {
                if (!isNondecreasing(bottomToTop.get(top), bottomToTop.get(below), cost)) {
                    inversions++;
                }
            }
        }
        return inversions;
    }

    static <T> int countDistinctCosts(List<T> bottomToTop, ToIntFunction<T> cost) {
        Set<Integer> costs = new HashSet<>();
        for (T card : bottomToTop) {
            costs.add(cost.applyAsInt(card));
        }
        return costs.size();
    }

    static <T> void insertAscending(List<T> bottomToTop, T card, ToIntFunction<T> cost) {
        int cardCost = cost.applyAsInt(card);
        int index = bottomToTop.size();
        // Draw existing ties first. Stop just above the first more expensive card.
        while (index > 0 && cost.applyAsInt(bottomToTop.get(index - 1)) <= cardCost) {
            index--;
        }
        bottomToTop.add(index, card);
    }

    static <T> void partitionByTopPivot(List<T> bottomToTop, ToIntFunction<T> cost) {
        int top = bottomToTop.size() - 1;
        if (top < 1) {
            return;
        }
        T pivot = bottomToTop.get(top);
        int pivotCost = cost.applyAsInt(pivot);
        List<T> partitioned = new ArrayList<>(bottomToTop.size());
        List<T> lower = new ArrayList<>();
        for (T card : bottomToTop.subList(0, top)) {
            if (cost.applyAsInt(card) < pivotCost) {
                lower.add(card);
            } else {
                partitioned.add(card);
            }
        }
        partitioned.add(pivot);
        partitioned.addAll(lower);
        Collections.copy(bottomToTop, partitioned);
    }

    static <T> void sortDescending(List<T> bottomToTop, ToIntFunction<T> cost) {
        if (bottomToTop.size() > 1) {
            bottomToTop.sort(Comparator.comparingInt(cost));
        }
    }

    static <T> int findLowestCostIndexFromTop(List<T> bottomToTop, ToIntFunction<T> cost) {
        int lowestIndex = -1;
        int lowestCost = Integer.MAX_VALUE;
        for (int index = bottomToTop.size() - 1; index >= 0; index--) {
            int currentCost = cost.applyAsInt(bottomToTop.get(index));
            if (lowestIndex == -1 || currentCost < lowestCost) {
                lowestIndex = index;
                lowestCost = currentCost;
            }
        }
        return lowestIndex;
    }
}
