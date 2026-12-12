package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.DrawNonSkillAction;
import com.megacrit.cardcrawl.actions.common.RemoveSpecificPowerAction;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.powers.AbstractPower;
import java.util.IdentityHashMap;
import java.util.Map;

public class StaticPulsePower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("StaticPulsePower");
    private final Map<AbstractCard, Integer> discountedCards = new IdentityHashMap<>();
    // Each application starts its own pair; reapplication never resets older progress.
    private int waitingOne;
    private int waitingTwo = 1;

    public StaticPulsePower(AbstractPlayer player) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = 1;
        this.type = PowerType.BUFF;
        this.isTurnBased = true;
        loadRegion("draw");
        updateDescription();
    }

    public void discountSkill(AbstractCard card) {
        // As with potion-generated cards, X-cost and unplayable cards keep their costs.
        if (this.amount > 0 && card.type == AbstractCard.CardType.SKILL && card.costForTurn > 0) {
            this.discountedCards.putIfAbsent(card, card.costForTurn);
            card.setCostForTurn(0);
        }
    }

    @Override
    public void onUseCard(AbstractCard card, UseCardAction action) {
        if (this.amount <= 0 || card.dontTriggerOnUseCard) { return; }
        int draws = this.waitingOne;
        this.waitingOne = this.waitingTwo;
        this.waitingTwo = draws;
        if (draws > 0) {
            flash();
            addToBot(new DrawNonSkillAction((AbstractPlayer) this.owner, draws));
        }
        updateDescription();
    }

    @Override
    public void onAfterUseCard(AbstractCard card, UseCardAction action) {
        // Restore after payment/effect resolution, before a returning card can be played again.
        restoreCost(card, this.discountedCards.remove(card));
    }

    private static void restoreCost(AbstractCard card, Integer previousCost) {
        if (previousCost != null && card.costForTurn == 0 && card.cost > 0) {
            card.costForTurn = previousCost;
            card.isCostModifiedForTurn = card.costForTurn != card.cost;
        }
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(stackAmount);
        this.waitingTwo += stackAmount;
        updateDescription();
    }

    @Override
    public void atEndOfTurn(boolean isPlayer) {
        if (isPlayer) {
            expire();
        }
    }

    @Override
    public void atEndOfRound() {
        // A thread can create this effect after normal player-end callbacks have run.
        expire();
    }

    private void expire() {
        if (this.amount <= 0) { return; }
        onRemove();
        addToBot(new RemoveSpecificPowerAction(this.owner, this.owner, this));
    }

    @Override
    public void onRemove() {
        this.amount = this.waitingOne = this.waitingTwo = 0;
        this.discountedCards.forEach(StaticPulsePower::restoreCost);
        this.discountedCards.clear();
    }

    @Override
    public void updateDescription() {
        String[] text = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).DESCRIPTIONS;
        this.description = text[0] + this.waitingOne + text[1] + this.waitingTwo + text[2];
    }
}
