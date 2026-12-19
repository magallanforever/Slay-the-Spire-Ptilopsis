package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class BubbleSort extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(BubbleSort.class.getSimpleName());

    public BubbleSort() {
        super(ID, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
        this.tags.add(PtilopsisCardTags.ALGORITHM);
        this.damage = this.baseDamage = 3;
        this.magicNumber = this.baseMagicNumber = 4;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        int topCount = this.magicNumber;
        addToBot(new AbstractGameAction() {
            @Override
            public void update() {
                int inversions = DrawPileOrder.sortTopAndCountInversions(
                        player.drawPile.group, topCount, CardCostOrder::effectiveCost);
                player.drawPile.applyPowers();
                int hit = calculateInversionDamage(monster, inversions);
                addToTop(new DamageAction(monster, new DamageInfo(player, hit, damageTypeForTurn),
                        AttackEffect.SLASH_DIAGONAL));
                this.isDone = true;
            }
        });
    }

    private int calculateInversionDamage(AbstractMonster monster, int inversions) {
        int previewBase = this.baseDamage;
        int previewDamage = this.damage;
        boolean previewModified = this.isDamageModified;
        try {
            this.baseDamage = (int) Math.min(Integer.MAX_VALUE, previewBase + (long) inversions);
            calculateCardDamage(monster);
            return this.damage;
        } finally {
            this.baseDamage = previewBase;
            this.damage = previewDamage;
            this.isDamageModified = previewModified;
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(1);
            upgradeMagicNumber(2);
        }
    }
}
