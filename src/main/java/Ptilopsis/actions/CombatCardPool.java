package Ptilopsis.actions;

import Ptilopsis.character.PtilopsisCharacter;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Collects own-class templates in source pool order, one per card ID. */
final class CombatCardPool {
    private CombatCardPool() { }

    static List<AbstractCard> collect(Predicate<AbstractCard> eligible) {
        Map<String, AbstractCard> candidates = new LinkedHashMap<>();
        for (CardGroup pool : new CardGroup[] {AbstractDungeon.srcCommonCardPool,
                AbstractDungeon.srcUncommonCardPool, AbstractDungeon.srcRareCardPool}) {
            if (pool == null) { continue; }
            for (AbstractCard card : pool.group) {
                if (card.color == PtilopsisCharacter.Enums.PTILOPSIS_COLOR && eligible.test(card)) {
                    candidates.putIfAbsent(card.cardID, card);
                }
            }
        }
        return new ArrayList<>(candidates.values());
    }
}
