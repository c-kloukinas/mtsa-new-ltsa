package ltsa.lts;

import java.util.BitSet;
import java.util.Vector;

public interface Animator {

    /**
    * initialises the Animator with the list of
    * actions that are to be controlled
    * menu is a vector of strings
    * returns bitset of eligible menu actions
    */
    BitSet initialise(Vector menu);

    /*
    * returns the alphabet of names from menu
    * that are contained in the model alphabet
    * indexes in this string array are consistent with
    * the bitsets returned by the step operations.
    * if menu was null then the complete model alphabet is returned
    */
    String[] getMenuNames();

    /*
    * returns the model alphabet
    */
    String[] getAllNames();

    /**
    * causes the Animator to take a single step
    * by choosing one of the eligible menu actions
    * returns a bitset of eligible menu actions
    */
    BitSet menuStep(int choice);

    /**
    * causes the Animator to take a single step
    * by choosing one of the eligible non-menu actions
    */
    BitSet singleStep();

    /**
    * return the action number in AllNames
    * of the last action chosen and executed
    */
    int actionChosen();

    /**
    * return the action name
    * of the last action chosen and executed
    */
    String actionNameChosen();


    /**
    * return true if error state has been reached
    */
    boolean isError();
    
    /**
    * return true if END state has been reached
    */
    boolean isEnd();

    /**
    * returns true if there is an eligible action
    * that is not a menu action
    */
    boolean nonMenuChoice();


    /**
    * returns the bitset of menu actions with higher/lower priority
    */
    BitSet getPriorityActions();

    /**
    * returns true if priority actions are low priority
    * flase if they are low priority
    */
    boolean getPriority();

    /*
    * prints message on LTSA window
    */
    void message(String msg);
    
    /*
    * -- these are used for replaying error traces
    */
    
    /* 
    * returns true if error trace exists
    */
    boolean hasErrorTrace();
    
    /*
    *returns true if next element in the trace is eligible
    */
    boolean traceChoice();
     
     /*
     *execute next step in error trace
     */
     BitSet traceStep();
}