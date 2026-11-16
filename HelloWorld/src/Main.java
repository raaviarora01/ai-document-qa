//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main {
    public static void main(String[] args) {
        int arr[] = new int[]{4, 5, 6, 7, 0, 1, 2};
        int target = 0;
        int n = arr.length;
        int left = 0;
        int right = n - 1;

        while(left <= right){
            int mid = (left + right)/2;
            if(arr[mid] == target) System.out.println("Output: " + mid);

            if(arr[left] <= arr[mid]) {
                if (arr[left] <= target && target < arr[mid]) {
                    right = mid - 1;
                } else {
                    left = mid + 1;
                }
            } else {
                if(arr[mid] < target && target <= arr[right]){
                    left = mid + 1;
                } else {
                    right = mid -1;
                }
            }
        }
    }
}