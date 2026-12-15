package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.ThreadCommandAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Memcpy extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Memcpy.class.getSimpleName());

    public Memcpy() {
        super(ID, 1, CardType.ATTACK, CardRarity.UNCOMMON, CardTarget.ENEMY);
        this.damage = this.baseDamage = 7;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.DUPLICATE_LEFTMOST));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(3);
        }
    }
}
