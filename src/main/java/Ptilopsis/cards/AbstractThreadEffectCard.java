package Ptilopsis.cards;

import Ptilopsis.threads.ThreadFunction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Consumable Skills that construct a fixed thread. */
public abstract class AbstractThreadEffectCard extends AbstractPtilopsisCard {
    protected AbstractThreadEffectCard(String id, int cost, CardRarity rarity) {
        super(id, cost, CardType.SKILL, rarity, CardTarget.SELF);
        this.exhaust = true;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        beforeInstall(player, monster);
        installReadOnlyThread(player, createThreadEffect());
    }

    protected void beforeInstall(AbstractPlayer player, AbstractMonster monster) {
    }

    protected abstract ThreadFunction createThreadEffect();
}
