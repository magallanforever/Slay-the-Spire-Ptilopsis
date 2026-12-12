package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import basemod.abstracts.AbstractCardModifier;
import basemod.cardmods.ExhaustMod;
import basemod.helpers.CardModifierManager;
import com.megacrit.cardcrawl.cards.AbstractCard;

/** Persists the generated card's cost and Exhaust through BaseMod's combat copies. */
public final class RandomFormCardMod extends ExhaustMod {
    private static final String ID = Ptilopsis.makeID("RandomFormCard");
    private final boolean addExhaustText;

    public RandomFormCardMod(boolean addExhaustText) {
        this.addExhaustText = addExhaustText;
    }

    public static boolean isGenerated(AbstractCard card) {
        return CardModifierManager.hasModifier(card, ID);
    }

    @Override
    public String identifier(AbstractCard card) { return ID; }

    @Override
    public boolean shouldApply(AbstractCard card) { return !isGenerated(card); }

    @Override
    public String modifyDescription(String description, AbstractCard card) {
        return this.addExhaustText ? super.modifyDescription(description, card) : description;
    }

    @Override
    public void onInitialApplication(AbstractCard card) { applyProperties(card); }

    @Override
    public void onDrawn(AbstractCard card) { applyProperties(card); }

    @Override
    public void onApplyPowers(AbstractCard card) { applyProperties(card); }

    private static void applyProperties(AbstractCard card) {
        if (card.cost != 0) { card.isCostModified = true; }
        card.cost = card.costForTurn = 0;
        card.exhaust = true;
    }

    @Override
    public AbstractCardModifier makeCopy() { return new RandomFormCardMod(this.addExhaustText); }
}
