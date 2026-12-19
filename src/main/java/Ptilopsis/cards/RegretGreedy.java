package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.unique.DiscardPileToTopOfDeckAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class RegretGreedy extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(RegretGreedy.class.getSimpleName());

    public RegretGreedy() {
        super(ID, 1, CardType.SKILL, CardRarity.COMMON, CardTarget.SELF);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.block = this.baseBlock = 3;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        gainBlock(player);
        drawCards(player, 1);
        addToBot(new DiscardPileToTopOfDeckAction(player));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeBlock(1);
        }
    }
}
