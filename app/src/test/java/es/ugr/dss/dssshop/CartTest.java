package es.ugr.dss.dssshop;
import es.ugr.dss.dssshop.model.*;
import es.ugr.dss.dssshop.util.Money;
import java.math.BigDecimal;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class CartTest {
    private Product p(long id,String price) { return new Product(id,"Producto "+id,new BigDecimal(price),null); }
    @Test public void addingSameProductIncrementsOneLine() {
        Cart c=new Cart(); c.add(p(1,"2.10")); c.add(p(1,"2.10"));
        assertEquals(1,c.lines().size()); assertEquals(2,c.count()); assertEquals(new BigDecimal("4.20"),c.total());
    }
    @Test public void decimalArithmeticDoesNotAccumulateBinaryError() {
        Cart c=new Cart(); c.add(p(1,"0.10")); c.add(p(2,"0.20")); assertEquals(new BigDecimal("0.30"),c.total());
    }
    @Test public void decrementingToZeroRemovesLine() {
        Cart c=new Cart(); c.add(p(1,"2.10")); c.change(1L,-1); assertEquals(0,c.count()); assertFalse(c.canCheckout());
    }
    @Test public void removeAndClearUpdateTotal() {
        Cart c=new Cart(); c.add(p(1,"2.10")); c.add(p(2,"1.20")); c.remove(1L);
        assertEquals(new BigDecimal("1.20"),c.total()); c.clear(); assertEquals(new BigDecimal("0.00"),c.total());
    }
    @Test public void quantitiesAreBounded() {
        Cart c=new Cart(); for(int i=0;i<99;i++) c.add(p(1,"1.00"));
        assertThrows(IllegalStateException.class,()->c.add(p(1,"1.00"))); assertEquals(99,c.count());
    }
    @Test public void invalidProductIsRejected() {
        Cart c=new Cart(); assertThrows(IllegalArgumentException.class,()->c.add(new Product(null,"x",BigDecimal.ONE,null)));
        assertThrows(IllegalArgumentException.class,()->c.add(p(1,"-1"))); assertEquals(0,c.count());
    }
    @Test public void missingProductStaysVisibleButBlocksCheckout() {
        Cart c=new Cart(); c.add(p(1,"1")); c.reconcile(Collections.emptyList());
        assertEquals(1,c.lines().size()); assertFalse(c.lines().get(0).isAvailable()); assertFalse(c.canCheckout());
    }
    @Test public void refreshUsesCurrentPrice() {
        Cart c=new Cart(); c.add(p(1,"1")); c.reconcile(Collections.singletonList(p(1,"2.50")));
        assertEquals(new BigDecimal("2.50"),c.total()); assertTrue(c.canCheckout());
    }
    @Test public void restorationKeepsQuantitiesAndMoney() {
        Cart c=new Cart(); c.restore(Collections.singletonList(new CartLine(p(1,"2.35"),3,true)));
        assertEquals(3,c.count()); assertEquals(new BigDecimal("7.05"),c.total());
    }
    @Test public void invalidStoredQuantityIsRejected() {
        Cart c=new Cart(); assertThrows(IllegalArgumentException.class,()->c.restore(Collections.singletonList(new CartLine(p(1,"1"),0,true))));
        assertEquals(0,c.count());
    }
    @Test public void duplicateStoredLinesAreRejected() {
        Cart c=new Cart(); var line=new CartLine(p(1,"1"),1,true);
        assertThrows(IllegalArgumentException.class,()->c.restore(Arrays.asList(line,line))); assertEquals(0,c.count());
    }
    @Test public void returnedListDoesNotExposeCartCollection() {
        Cart c=new Cart(); c.add(p(1,"1")); c.lines().clear(); assertEquals(1,c.count());
    }
    @Test public void euroFormattingUsesTwoDecimals() { assertTrue(Money.format(new BigDecimal("0.3")).contains("0,30")); }
}
