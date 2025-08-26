// Internal node class

import java.util.*;

class InternalNode extends Node {
   List<Node> children;

   InternalNode() {
       keys = new ArrayList<>();
       children = new ArrayList<>();
   }

   @Override
   boolean isLeaf() {
       return false;
   }
}