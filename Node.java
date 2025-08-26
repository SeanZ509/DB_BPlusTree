// Abstract Node class

import java.util.*;

abstract class Node {
   List<String> keys;
   Node parent;
   abstract boolean isLeaf();
}