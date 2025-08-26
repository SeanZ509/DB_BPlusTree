// Leaf node class

import java.util.*;

class LeafNode extends Node {
   List<Integer> values; // word frequencies
   LeafNode next;

   LeafNode() {
       keys = new ArrayList<>();
       values = new ArrayList<>();
   }

   @Override
   boolean isLeaf() {
       return true;
   }
}