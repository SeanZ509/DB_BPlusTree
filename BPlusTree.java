// Main B+ Tree class

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.io.*;
import java.util.*;

public class BPlusTree {
    private final int order;
    private Node root;
    private final Set ignoreTable;

    public BPlusTree(int order, Set ignoreSet) {
        this.order = order;
        this.root = new LeafNode();
        this.root.parent = null;
        ignoreTable = ignoreSet;
    }
    
   /**
     * Inserts a word into the B+ tree. If the word already exists, its frequency is incremented.
     * This method serves as the entry point for all insert operations and internally handles
     * tree navigation, insertion, and node splitting when needed.
     * Stop words are not added to the tree.
     */
    public boolean insert(String word) {
         if (ignoreTable.contains(word)) {
            return false; 
         }

         Node cur = root;
         while (!cur.isLeaf()) {
            InternalNode n = (InternalNode) cur;
            int i = 0;
            while (i < n.keys.size() && word.compareTo(n.keys.get(i)) >= 0) {
               i++;
            }
            cur = n.children.get(i);
         }
      
         LeafNode l = (LeafNode) cur;
         for (int i = 0; i < l.keys.size(); i++) {
            if (l.keys.get(i).equals(word)) {
               l.values.set(i, l.values.get(i) + 1);
               return true;
            }
         }

         int insertIndex = 0;
         while (insertIndex < l.keys.size() && word.compareTo(l.keys.get(insertIndex)) > 0) {
            insertIndex++;
         }
      
         l.keys.add(insertIndex, word);
         l.values.add(insertIndex, 1);
         if (l.keys.size() > order) {
            int half = (order + 1) / 2;
            LeafNode newL = new LeafNode();
            newL.keys.addAll(l.keys.subList(half, l.keys.size()));
            newL.values.addAll(l.values.subList(half, l.values.size()));
   
            l.keys.subList(half, l.keys.size()).clear();
            l.values.subList(half, l.values.size()).clear();
      
            newL.next = l.next;
            l.next = newL;
            String key = newL.keys.get(0);
      
            if (l == root) {
               InternalNode newRoot = new InternalNode();
               newRoot.keys.add(key);
               newRoot.children.add(l);
               newRoot.children.add(newL);
               root = newRoot;
               l.parent = newRoot;
               newL.parent = newRoot;
            } 
            else {
               InternalNode p = (InternalNode) l.parent;
               insertIntoParent(p, l, key, newL);
            }
         }
         return true;
   }

   private void insertIntoParent(InternalNode parent, Node left, String key, Node right) {
      int insertIndex = parent.children.indexOf(left) + 1;
      parent.keys.add(insertIndex - 1, key);
      parent.children.add(insertIndex, right);
      right.parent = parent;
  
      if (parent.keys.size() > order) {
          int mid = parent.keys.size() / 2;
          String promoteKey = parent.keys.get(mid);
          InternalNode newRight = new InternalNode();
          List<String> rightKeys = new ArrayList<>(parent.keys.subList(mid + 1, parent.keys.size()));
          List<Node> rightChildren = new ArrayList<>(parent.children.subList(mid + 1, parent.children.size()));
          newRight.keys.addAll(rightKeys);
          newRight.children.addAll(rightChildren);
          for (Node child : rightChildren) {
              child.parent = newRight;
          }

          parent.keys.subList(mid, parent.keys.size()).clear();
          parent.children.subList(mid + 1, parent.children.size()).clear();
          if (parent == root) {
              InternalNode newRoot = new InternalNode();
              newRoot.keys.add(promoteKey);
              newRoot.children.add(parent);
              newRoot.children.add(newRight);
              parent.parent = newRoot;
              newRight.parent = newRoot;
              root = newRoot;
          } else {
              insertIntoParent((InternalNode) parent.parent, parent, promoteKey, newRight);
          }
      }
  }
    
   /**
    * Performs an exact match search for the given word key.
    * Returns the frequency count if found; otherwise, returns null.
    */    
   public int search(String word) {
      Node cur = root;

      while (!cur.isLeaf()) {
          InternalNode n = (InternalNode) cur;
          int i = 0;
          while (i < n.keys.size() && word.compareTo(n.keys.get(i)) >= 0) {
              i++;
          }
          cur = n.children.get(i);
      }

      LeafNode l = (LeafNode) cur;
      for (int i = 0; i < l.keys.size(); i++) {
          if (l.keys.get(i).equals(word)) {
              return l.values.get(i);
          }
      }
  
      return 0;
   }

   /**
     * Performs a lexicographic range search over keys from key1 to key2 inclusive.
     * Returns a map of key-value pairs (key is the word, value is the frequency) that fall within the range.
     */    
   public Map<String, Integer> searchRange(String word1, String word2) {
      Map<String, Integer> result = new LinkedHashMap<>();
      Node cur = root;
      while (!cur.isLeaf()) {
          InternalNode n = (InternalNode) cur;
          int i = 0;
          while (i < n.keys.size() && word1.compareTo(n.keys.get(i)) >= 0) {
              i++;
          }
          cur = n.children.get(i);
      }
  
      LeafNode l = (LeafNode) cur;
      while (l != null) {
          for (int i = 0; i < l.keys.size(); i++) {
              String word = l.keys.get(i);
              if (word.compareTo(word2) > 0) {
                  return result; 
              }
              if (word.compareTo(word1) >= 0 && word.compareTo(word2) <= 0) {
                  result.put(word, l.values.get(i));
              }
          }
          l = l.next;
      }
      return result;
   }

    
    // Parse a document and insert words; Don't need to change this method.
   public void indexText(String text) {
      for (String word : text.split("\\W+")) {
         if (!word.isEmpty()) {
            insert(word.toLowerCase());
         }
      }
   }

  /**
   * Prints the structure of the B+ Tree level by level.
   * Internal nodes show their keys; leaf nodes show their keys as well.
   * This is useful for debugging and visually verifying the structure of the tree.
   */
   public void printTree() {
      if (root == null) {
         System.out.println("Tree has no contents");
         return;
      }
      Queue<Node> q = new LinkedList<>();
      Queue<Integer> levels = new LinkedList<>();
      q.add(root);
      levels.add(0);
      int curLevel = -1;

      while (!q.isEmpty()) {
         Node node = q.poll();
         int level = levels.poll();
         if (level != curLevel) {
            curLevel = level;
            System.out.println("Level " + curLevel + " - ");
         }
         if (node.isLeaf()) {
            LeafNode l = (LeafNode) node;
            System.out.print("Leaf " + l.keys + "  ");
         } 
         else {
            InternalNode n = (InternalNode) node;
            System.out.print("Internal " + n.keys + "  ");
            for (Node child : n.children) {
                  q.add(child);
                  levels.add(level + 1);
            }
         }
         if (!q.isEmpty() && levels.peek() != curLevel) {
            System.out.println();
         }
      }
      System.out.println(); 
   }

   public static void main(String[] args)
   {
      HashSet<String> ignoreSet = new HashSet<String> (); 
      Document document = null;
      String doc_text = "";
      String[] tokenized_text = null;
      BPlusTree tree;
      Scanner fin;
      Scanner kb;
      
      //Check for valid arguments
      if(args.length != 2)
      {
         System.out.println("ERROR: Incorrect format for command line arguments.");
         System.out.println("java WordFrequency <URL> <ignore_file_name.txt>");
         System.out.println("Exiting.");
         System.exit(-1);
      }
      
      System.out.println("Processing HTML. Please wait...");
      
      //Read stopwords into ignoreSet
      try
      {
         fin = new Scanner(new File(args[1]));
         while(fin.hasNextLine())
         {
            ignoreSet.add(fin.nextLine());
         }
         fin.close();
      }
      catch(Exception e)
      {
         System.out.println("File IO Exception; initializing BPlusTree without stopwords.");
      }            
              
      // Get html, convert html to string, and tokenize string
      try
      {
         document = Jsoup.connect(args[0]).get();
         doc_text = document.text();
         tokenized_text = doc_text.split("(\\W+)?\\s(\\W+)?");
      }
      catch(Exception e)
      {
         System.out.println(e.toString());
         System.exit(-1);
      }
      
      
      // Build inital tree
      tree = new BPlusTree(3, ignoreSet);

      for(String s: tokenized_text)
      {
         tree.indexText(s);
      }
            
      mainMenu(tree);
   }
   
   private static void mainMenu(BPlusTree tree)
   {
      Scanner kb = new Scanner(System.in);
      String userInput;
      int menuSelect = 0;
      Boolean validSelect = true;
      Boolean quit = false;
      
      do
      {
         System.out.println();
         
         //Show menu
         System.out.println("MAIN MENU");
         System.out.println("1) Search a word.");
         System.out.println("2) Search by range.");
         System.out.println("3) Insert a word.");
         System.out.println("4) Display tree nodes.");
         System.out.println("5) Quit.");
         
         do
         {
            System.out.print("Select an option: ");
            
            validSelect = true;
            
            //Get user selection
            userInput = kb.nextLine();
            
            //Validate selection input
            try
            {
               menuSelect = Integer.parseInt(userInput);
               
               if(menuSelect < 1 || menuSelect > 5)
               {
                  System.out.println("Invalid selection. Enter an integer from 1 to 5.");
                  validSelect = false;
               }
            }
            catch(NumberFormatException nfe)
            {
               System.out.println("Invalid selection. Enter an integer from 1 to 5.");
               validSelect = false;
            }
         } while(!validSelect);
         
         System.out.println();
         
         //menu selection
         switch(menuSelect)
         {
            case 1:
               // exact search
               System.out.print("Enter word to search: ");
               String searchword = kb.nextLine();
               System.out.println("Frequency of " + searchword + ": " + tree.search(searchword));
               break;
               
            case 2:
               // range search
               System.out.print("Enter start word to search: ");     
               String startWord = kb.nextLine();
               startWord = startWord.toLowerCase();     
               System.out.print("Enter end word to search: ");      
               String endWord = kb.nextLine();
               endWord = endWord.toLowerCase();
               System.out.println("Range search from " + startWord + " to " + endWord + ": " + tree.searchRange(startWord, endWord));
               break;
               
            case 3:
              // insert new word or update frequency
               System.out.print("Enter word to insert: ");
               String word = kb.nextLine();
               if(tree.insert(word.toLowerCase()))
               {
                  System.out.println("Word \"" + word + "\" inserted");
               }
               else
               {
                  System.out.println("Word \"" + word + "\" found in ignore list, not inserted.");
               }
               break;
            
            case 4:
               // display tree structure
               tree.printTree();
               break;
                              
            default:
               quit = true;
               break;
         }
         
      }while(!quit);
      
      System.out.println("Quitting.");
   }
}
