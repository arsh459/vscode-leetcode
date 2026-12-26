/*
 * @lc app=leetcode id=21 lang=java
 *
 * [21] Merge Two Sorted Lists
 *
 * https://leetcode.com/problems/merge-two-sorted-lists/description/
 *
 * algorithms
 * Easy (69.04%)
 * Likes:    25562
 * Dislikes: 2485
 * Total Accepted:    6.8M
 * Total Submissions: 9.8M
 * Testcase Example:  '[1,2,4]\n[1,3,4]'
 *
 * You are given the heads of two sorted linked lists list1 and list2.
 * 
 * Merge the two lists into one sorted list. The list should be made by
 * splicing together the nodes of the first two lists.
 * 
 * Return the head of the merged linked list.
 * 
 * 
 * Example 1:
 * 
 * 
 * Input: list1 = [1,2,4], list2 = [1,3,4]
 * Output: [1,1,2,3,4,4]
 * 
 * 
 * Example 2:
 * 
 * 
 * Input: list1 = [], list2 = []
 * Output: []
 * 
 * 
 * Example 3:
 * 
 * 
 * Input: list1 = [], list2 = [0]
 * Output: [0]
 * 
 * 
 * 
 * Constraints:
 * 
 * 
 * The number of nodes in both lists is in the range [0, 50].
 * -100 <= Node.val <= 100
 * Both list1 and list2 are sorted in non-decreasing order.
 * 
 * 
 */

// @lc code=start
/**
 * Definition for singly-linked list.
 * public class ListNode {
 *     int val;
 *     ListNode next;
 *     ListNode() {}
 *     ListNode(int val) { this.val = val; }
 *     ListNode(int val, ListNode next) { this.val = val; this.next = next; }
 * }
 */
class Solution {

    public ListNode add(ListNode head, int data){
        if(head == null){
            head = new ListNode(data);
            return head;
        }
        head.next = new ListNode(data);
        return head.next;
    } 


    public ListNode mergeTwoLists(ListNode list1, ListNode list2) {
        // we can make a separate linked list which will increase the space complexity
        // we will insert the element at desired location

        ListNode l1 = list1;
        ListNode l2 = list2;

        ListNode l3 = null;
        ListNode l3Head = null;

        while(l1 != null && l2 != null){
            if(l1.val <= l2.val){
                l3 = add(l3, l1.val);
                l1 = l1.next;
            }else{
                l3 = add(l3, l2.val);
                l2 = l2.next;
            }

            if(l3Head == null){
                l3Head = l3;
            }
        }

        while(l1 != null){
            l3 = add(l3, l1.val);
            l1 = l1.next;

            if(l3Head == null){
                l3Head = l3;
            }
        }

        while(l2 != null){
            l3 = add(l3, l2.val);
            l2 = l2.next;

            if(l3Head == null){
                l3Head = l3;
            }
        }

        return l3Head;
    }
}
// @lc code=end

